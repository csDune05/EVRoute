package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.application.usecase.FindRouteToBestStationUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.MultiCriteriaStationScorer;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import com.evroute.routing.domain.service.StationReadModelEvaluator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FindRouteToBestStationUseCaseImpl implements FindRouteToBestStationUseCase {

    private static final int OVERFETCH_MULTIPLIER = 2;
    private static final int MAX_OVERFETCH_ROWS = 120;

    private final VehicleProfileQueryPort vehicleProfileQueryPort;
    private final RoadGraphPort roadGraphPort;
    private final StationReadModelQueryPort stationReadModelQueryPort;
    private final StationReadModelEvaluator stationEvaluator;
    private final MultiCriteriaStationScorer stationScorer;
    private final RoutingBoundingBoxCalculator boundingBoxCalculator;
    private final RoutingGraphConfig graphConfig;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public BestStationRouteResult execute(FindBestStationRouteCommand command) {
        VehicleProfile profile = vehicleProfileQueryPort.findActiveByCode(command.vehicleProfile())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Hồ sơ phương tiện " + command.vehicleProfile() + " hiện không hoạt động."
                ));

        SnappedPoint originSnap = roadGraphPort.snapToMainComponent(
                command.origin(),
                profile.id(),
                graphConfig.snapMaxDistanceMeters()
        ).orElseThrow(() -> new DomainException(
                RouteErrorCode.ROUTE_NOT_FOUND,
                "Không tìm thấy đoạn đường phù hợp gần điểm xuất phát trong phạm vi phủ sóng."
        ));

        Instant now = Instant.now(clock);
        int fetchLimit = Math.min(command.maxCandidates() * OVERFETCH_MULTIPLIER, MAX_OVERFETCH_ROWS);
        List<StationReadCandidate> rawCandidates = stationReadModelQueryPort.findCandidatesWithinRadius(
                command.origin(),
                command.vehicleProfile(),
                command.searchRadiusMeters(),
                command.filter(),
                fetchLimit
        );

        List<PreEvaluatedCandidate> eligible = filterAndEvaluateMetadata(rawCandidates, command, now);
        if (eligible.isEmpty()) {
            throw new DomainException(RouteErrorCode.NO_SUITABLE_STATION_FOUND);
        }

        BoundingBox searchBounds = computeCandidateBounds(
                originSnap.snappedLocation(),
                eligible,
                graphConfig.bboxInitialBufferDegrees()
        );
        Set<Long> targetNodeIds = extractTargetNodeIds(eligible);
        Map<Long, NodeRouteCost> routeCosts = roadGraphPort.computeOneToManyCosts(
                profile.id(),
                originSnap.nodeId(),
                targetNodeIds,
                command.routeObjective(),
                searchBounds
        );

        if (routeCosts.isEmpty()) {
            searchBounds = computeCandidateBounds(
                    originSnap.snappedLocation(),
                    eligible,
                    graphConfig.bboxFallbackBufferDegrees()
            );
            routeCosts = roadGraphPort.computeOneToManyCosts(
                    profile.id(),
                    originSnap.nodeId(),
                    targetNodeIds,
                    command.routeObjective(),
                    searchBounds
            );
        }

        List<EvaluatedStationCandidate> reachable = combineWithRouteCosts(eligible, routeCosts);
        if (reachable.isEmpty()) {
            throw new DomainException(RouteErrorCode.NO_SUITABLE_STATION_FOUND);
        }

        List<RankedStationRoute> ranked = stationScorer.rank(reachable, command.effectiveWeights());
        List<RankedStationRoute> topRecommendations = ranked.subList(0, Math.min(command.limit(), ranked.size()));

        if (command.includeGeometry()) {
            topRecommendations = attachGeometries(
                    topRecommendations,
                    profile.id(),
                    originSnap,
                    command,
                    searchBounds
            );
        }

        return new BestStationRouteResult(
                command.vehicleProfile(),
                command.routeObjective(),
                originSnap,
                command.effectiveWeights(),
                reachable.size(),
                topRecommendations,
                now
        );
    }

    private List<PreEvaluatedCandidate> filterAndEvaluateMetadata(
            List<StationReadCandidate> rawCandidates,
            FindBestStationRouteCommand command,
            Instant now
    ) {
        List<PreEvaluatedCandidate> eligible = new ArrayList<>();

        for (StationReadCandidate candidate : rawCandidates) {
            OpeningStatus openingStatus = stationEvaluator.evaluateOpeningStatus(
                    candidate.openingHoursKnown(),
                    candidate.timezone(),
                    candidate.openingPeriods(),
                    now
            );
            ResolvedEffectivePrice effectivePrice = stationEvaluator.resolveEffectivePrice(
                    candidate.priceRules(),
                    command.filter().priceType(),
                    candidate.timezone(),
                    now
            );
            AvailabilityFreshness freshness = stationEvaluator.evaluateAvailabilityFreshness(
                    candidate.availabilityObservedAt(),
                    now,
                    graphConfig.availabilityFreshnessTtl()
            );
            AvailabilityState availabilityState = stationEvaluator.evaluateEffectiveAvailabilityState(
                    candidate.storedAvailabilityState(),
                    freshness
            );

            if (stationEvaluator.matchesEvaluatedFilters(
                    candidate,
                    openingStatus,
                    effectivePrice,
                    freshness,
                    command.filter()
            )) {
                eligible.add(new PreEvaluatedCandidate(
                        candidate,
                        openingStatus,
                        effectivePrice,
                        availabilityState,
                        freshness
                ));
                if (eligible.size() >= command.maxCandidates()) {
                    break;
                }
            }
        }

        return eligible;
    }

    private BoundingBox computeCandidateBounds(
            GeoPoint origin,
            List<PreEvaluatedCandidate> eligible,
            double bufferDegrees
    ) {
        List<GeoPoint> points = new ArrayList<>(eligible.size() + 1);
        points.add(origin);
        for (PreEvaluatedCandidate item : eligible) {
            points.add(item.candidate().location());
        }

        return boundingBoxCalculator.computeEnvelope(points, bufferDegrees);
    }

    private static Set<Long> extractTargetNodeIds(List<PreEvaluatedCandidate> eligible) {
        Set<Long> nodeIds = new LinkedHashSet<>(eligible.size());
        for (PreEvaluatedCandidate item : eligible) {
            nodeIds.add(item.candidate().targetNodeId());
        }

        return nodeIds;
    }

    private static List<EvaluatedStationCandidate> combineWithRouteCosts(
            List<PreEvaluatedCandidate> eligible,
            Map<Long, NodeRouteCost> routeCosts
    ) {
        List<EvaluatedStationCandidate> reachable = new ArrayList<>(eligible.size());
        for (PreEvaluatedCandidate item : eligible) {
            NodeRouteCost cost = routeCosts.get(item.candidate().targetNodeId());
            if (cost == null) {
                continue;
            }

            RouteSummary routeSummary = new RouteSummary(
                    cost.distanceMeters(),
                    cost.durationSeconds(),
                    cost.edgeCount()
            );
            reachable.add(new EvaluatedStationCandidate(
                    item.candidate(),
                    item.openingStatus(),
                    item.effectivePrice(),
                    item.availabilityState(),
                    item.availabilityFreshness(),
                    routeSummary
            ));
        }

        return reachable;
    }

    private List<RankedStationRoute> attachGeometries(
            List<RankedStationRoute> topRecommendations,
            short vehicleProfileId,
            SnappedPoint originSnap,
            FindBestStationRouteCommand command,
            BoundingBox searchBounds
    ) {
        Set<Long> topNodeIds = new LinkedHashSet<>(topRecommendations.size());
        for (RankedStationRoute rec : topRecommendations) {
            topNodeIds.add(rec.evaluatedCandidate().candidate().targetNodeId());
        }

        Map<Long, GeoLineString> geometries = roadGraphPort.computeOneToManyGeometries(
                vehicleProfileId,
                originSnap.nodeId(),
                topNodeIds,
                command.routeObjective(),
                searchBounds
        );

        List<RankedStationRoute> withGeometries = new ArrayList<>(topRecommendations.size());
        for (RankedStationRoute rec : topRecommendations) {
            long targetNodeId = rec.evaluatedCandidate().candidate().targetNodeId();
            GeoLineString geometry = targetNodeId == originSnap.nodeId()
                    ? new GeoLineString(List.of(
                            originSnap.snappedLocation(),
                            rec.evaluatedCandidate().candidate().location()
                    ))
                    : geometries.get(targetNodeId);
            withGeometries.add(rec.withGeometry(geometry));
        }

        return withGeometries;
    }

    private record PreEvaluatedCandidate(
            StationReadCandidate candidate,
            OpeningStatus openingStatus,
            ResolvedEffectivePrice effectivePrice,
            AvailabilityState availabilityState,
            AvailabilityFreshness availabilityFreshness
    ) {
    }
}

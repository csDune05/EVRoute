package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.FindCorridorStationsCommand;
import com.evroute.routing.application.usecase.FindCorridorStationsUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.CorridorStationsResult;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.CorridorStationOption;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import com.evroute.routing.domain.service.StationReadModelEvaluator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FindCorridorStationsUseCaseImpl implements FindCorridorStationsUseCase {

    private static final int MAX_CORRIDOR_FETCH = 40;

    private final VehicleProfileQueryPort vehicleProfileQueryPort;
    private final RoadGraphPort roadGraphPort;
    private final StationReadModelQueryPort stationReadModelQueryPort;
    private final StationReadModelEvaluator stationEvaluator;
    private final RoutingBoundingBoxCalculator boundingBoxCalculator;
    private final RoutingGraphConfig graphConfig;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public CorridorStationsResult execute(FindCorridorStationsCommand command) {
        VehicleProfile profile = vehicleProfileQueryPort.findActiveByCode(command.vehicleProfile())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Hồ sơ phương tiện " + command.vehicleProfile() + " hiện không hoạt động."
                ));

        SnappedPoint originSnap = snapOrThrow(command.origin(), profile.id(), "điểm xuất phát");
        SnappedPoint destinationSnap = snapOrThrow(command.destination(), profile.id(), "điểm đích");
        Instant now = Instant.now(clock);

        ComputedPath basePath = computePathOrThrow(
                profile.id(),
                originSnap.nodeId(),
                destinationSnap.nodeId(),
                originSnap.snappedLocation(),
                destinationSnap.snappedLocation(),
                command.routeObjective()
        );

        List<PreEvaluatedStation> eligibleCandidates = loadEligibleCorridorStations(
                basePath.geometry(),
                command,
                now
        );

        GeoLineString responseGeometry = command.includeBaseRouteGeometry() ? basePath.geometry() : null;
        if (eligibleCandidates.isEmpty()) {
            return new CorridorStationsResult(
                    command.vehicleProfile(),
                    command.routeObjective(),
                    originSnap,
                    destinationSnap,
                    basePath.summary(),
                    responseGeometry,
                    command.corridorBufferMeters(),
                    0,
                    List.of(),
                    now
            );
        }

        Set<Long> stationNodeIds = new LinkedHashSet<>(eligibleCandidates.size());
        List<GeoPoint> boundPoints = new ArrayList<>(eligibleCandidates.size() + 2);
        boundPoints.add(originSnap.snappedLocation());
        boundPoints.add(destinationSnap.snappedLocation());

        for (PreEvaluatedStation item : eligibleCandidates) {
            stationNodeIds.add(item.candidate().targetNodeId());
            boundPoints.add(item.candidate().location());
        }

        Map<Long, NodeRouteCost> costsFromOrigin = computeOneToManyWithFallback(
                profile.id(),
                originSnap.nodeId(),
                stationNodeIds,
                command.routeObjective(),
                boundPoints
        );

        Map<Long, NodeRouteCost> costsToDestination = computeManyToOneWithFallback(
                profile.id(),
                stationNodeIds,
                destinationSnap.nodeId(),
                command.routeObjective(),
                boundPoints
        );

        double baseDistance = basePath.summary().distanceMeters();
        double baseDuration = basePath.summary().durationSeconds();
        List<ScoredCorridorEntry> reachable = new ArrayList<>();

        for (PreEvaluatedStation item : eligibleCandidates) {
            long nodeId = item.candidate().targetNodeId();
            NodeRouteCost fromOrigin = costsFromOrigin.get(nodeId);
            NodeRouteCost toDestination = costsToDestination.get(nodeId);
            if (fromOrigin == null || toDestination == null) {
                continue;
            }

            double detourDistance = Math.max(
                    0.0,
                    (fromOrigin.distanceMeters() + toDestination.distanceMeters()) - baseDistance
            );
            double detourDuration = Math.max(
                    0.0,
                    (fromOrigin.durationSeconds() + toDestination.durationSeconds()) - baseDuration
            );

            if (command.maxDetourMeters() != null && detourDistance > command.maxDetourMeters()) {
                continue;
            }

            EvaluatedStationCandidate evaluated = new EvaluatedStationCandidate(
                    item.candidate(),
                    item.openingStatus(),
                    item.effectivePrice(),
                    item.availabilityState(),
                    item.availabilityFreshness(),
                    new RouteSummary(
                            fromOrigin.distanceMeters(),
                            fromOrigin.durationSeconds(),
                            fromOrigin.edgeCount()
                    )
            );

            reachable.add(new ScoredCorridorEntry(
                    evaluated,
                    fromOrigin.distanceMeters(),
                    fromOrigin.durationSeconds(),
                    toDestination.distanceMeters(),
                    toDestination.durationSeconds(),
                    detourDistance,
                    detourDuration
            ));
        }

        reachable.sort(Comparator
                .comparingDouble(ScoredCorridorEntry::detourDistanceMeters)
                .thenComparingDouble(ScoredCorridorEntry::distanceFromOriginMeters)
                .thenComparing(entry -> entry.evaluated().candidate().stationId()));

        int resultSize = Math.min(command.limit(), reachable.size());
        List<CorridorStationOption> rankedOptions = new ArrayList<>(resultSize);
        for (int i = 0; i < resultSize; i++) {
            ScoredCorridorEntry entry = reachable.get(i);
            rankedOptions.add(new CorridorStationOption(
                    i + 1,
                    entry.evaluated(),
                    entry.distanceFromOriginMeters(),
                    entry.durationFromOriginSeconds(),
                    entry.distanceToDestinationMeters(),
                    entry.durationToDestinationSeconds(),
                    entry.detourDistanceMeters(),
                    entry.detourDurationSeconds()
            ));
        }

        return new CorridorStationsResult(
                command.vehicleProfile(),
                command.routeObjective(),
                originSnap,
                destinationSnap,
                basePath.summary(),
                responseGeometry,
                command.corridorBufferMeters(),
                reachable.size(),
                rankedOptions,
                now
        );
    }

    private List<PreEvaluatedStation> loadEligibleCorridorStations(
            GeoLineString baseGeometry,
            FindCorridorStationsCommand command,
            Instant now
    ) {
        List<StationReadCandidate> raw = stationReadModelQueryPort.findCandidatesAlongCorridor(
                baseGeometry,
                command.vehicleProfile(),
                command.corridorBufferMeters(),
                command.filters(),
                MAX_CORRIDOR_FETCH
        );

        List<PreEvaluatedStation> eligible = new ArrayList<>();
        for (StationReadCandidate candidate : raw) {
            OpeningStatus openingStatus = stationEvaluator.evaluateOpeningStatus(
                    candidate.openingHoursKnown(),
                    candidate.timezone(),
                    candidate.openingPeriods(),
                    now
            );
            ResolvedEffectivePrice effectivePrice = stationEvaluator.resolveEffectivePrice(
                    candidate.priceRules(),
                    command.filters().priceType(),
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
                    command.filters()
            )) {
                eligible.add(new PreEvaluatedStation(
                        candidate,
                        openingStatus,
                        effectivePrice,
                        availabilityState,
                        freshness
                ));
            }
        }

        return eligible;
    }

    private Map<Long, NodeRouteCost> computeOneToManyWithFallback(
            short vehicleProfileId,
            long originNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            List<GeoPoint> boundPoints
    ) {
        BoundingBox initialBounds = boundingBoxCalculator.computeEnvelope(
                boundPoints,
                graphConfig.bboxInitialBufferDegrees()
        );
        Map<Long, NodeRouteCost> costs = roadGraphPort.computeOneToManyCosts(
                vehicleProfileId,
                originNodeId,
                targetNodeIds,
                objective,
                initialBounds
        );
        if (!costs.isEmpty()) {
            return costs;
        }

        BoundingBox fallbackBounds = boundingBoxCalculator.computeEnvelope(
                boundPoints,
                graphConfig.bboxFallbackBufferDegrees()
        );

        return roadGraphPort.computeOneToManyCosts(
                vehicleProfileId,
                originNodeId,
                targetNodeIds,
                objective,
                fallbackBounds
        );
    }

    private Map<Long, NodeRouteCost> computeManyToOneWithFallback(
            short vehicleProfileId,
            Set<Long> sourceNodeIds,
            long destinationNodeId,
            RouteObjective objective,
            List<GeoPoint> boundPoints
    ) {
        BoundingBox initialBounds = boundingBoxCalculator.computeEnvelope(
                boundPoints,
                graphConfig.bboxInitialBufferDegrees()
        );
        Map<Long, NodeRouteCost> costs = roadGraphPort.computeManyToOneCosts(
                vehicleProfileId,
                sourceNodeIds,
                destinationNodeId,
                objective,
                initialBounds
        );
        if (!costs.isEmpty()) {
            return costs;
        }

        BoundingBox fallbackBounds = boundingBoxCalculator.computeEnvelope(
                boundPoints,
                graphConfig.bboxFallbackBufferDegrees()
        );

        return roadGraphPort.computeManyToOneCosts(
                vehicleProfileId,
                sourceNodeIds,
                destinationNodeId,
                objective,
                fallbackBounds
        );
    }

    private SnappedPoint snapOrThrow(GeoPoint point, short vehicleProfileId, String label) {
        return roadGraphPort.snapToMainComponent(point, vehicleProfileId, graphConfig.snapMaxDistanceMeters())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Không tìm thấy đoạn đường phù hợp gần " + label + " trong phạm vi phủ sóng."
                ));
    }

    private ComputedPath computePathOrThrow(
            short vehicleProfileId,
            long startNodeId,
            long endNodeId,
            GeoPoint startPoint,
            GeoPoint endPoint,
            RouteObjective objective
    ) {
        if (startNodeId == endNodeId) {
            GeoLineString line = new GeoLineString(List.of(startPoint, endPoint));
            return new ComputedPath(new RouteSummary(0.0, 0.0, 0), line, List.of());
        }

        BoundingBox initialBounds = boundingBoxCalculator.computeEnvelope(
                startPoint,
                endPoint,
                graphConfig.bboxInitialBufferDegrees()
        );
        Optional<ComputedPath> initial = roadGraphPort.findShortestPath(
                vehicleProfileId, startNodeId, endNodeId, objective, initialBounds, true, false
        );
        if (initial.isPresent()) {
            return initial.get();
        }

        BoundingBox fallbackBounds = boundingBoxCalculator.computeEnvelope(
                startPoint,
                endPoint,
                graphConfig.bboxFallbackBufferDegrees()
        );

        return roadGraphPort.findShortestPath(
                vehicleProfileId, startNodeId, endNodeId, objective, fallbackBounds, true, false
        ).orElseThrow(() -> new DomainException(RouteErrorCode.ROUTE_NOT_FOUND));
    }

    private record PreEvaluatedStation(
            StationReadCandidate candidate,
            OpeningStatus openingStatus,
            ResolvedEffectivePrice effectivePrice,
            AvailabilityState availabilityState,
            AvailabilityFreshness availabilityFreshness
    ) {
    }

    private record ScoredCorridorEntry(
            EvaluatedStationCandidate evaluated,
            double distanceFromOriginMeters,
            double durationFromOriginSeconds,
            double distanceToDestinationMeters,
            double durationToDestinationSeconds,
            double detourDistanceMeters,
            double detourDurationSeconds
    ) {
    }
}

package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.application.usecase.PlanEvTripUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.EvTripPlan;
import com.evroute.routing.domain.model.entity.PlannedChargingStop;
import com.evroute.routing.domain.model.entity.TripLeg;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.ChargingEstimate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.EnergyConsumptionEstimator;
import com.evroute.routing.domain.service.EvTripPlanner;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import com.evroute.routing.domain.service.StationReadModelEvaluator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlanEvTripUseCaseImpl implements PlanEvTripUseCase {

    private static final String ORIGIN_LABEL = "Điểm xuất phát";
    private static final String DESTINATION_LABEL = "Điểm đích";
    private static final int MAX_CORRIDOR_FETCH = 80;
    private static final int MAX_DIJKSTRA_STOP_CANDIDATES = 40;

    private final VehicleProfileQueryPort vehicleProfileQueryPort;
    private final RoadGraphPort roadGraphPort;
    private final StationReadModelQueryPort stationReadModelQueryPort;
    private final StationReadModelEvaluator stationEvaluator;
    private final EnergyConsumptionEstimator energyEstimator;
    private final EvTripPlanner evTripPlanner;
    private final RoutingBoundingBoxCalculator boundingBoxCalculator;
    private final RoutingGraphConfig graphConfig;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public EvTripPlan execute(PlanEvTripCommand command) {
        VehicleProfile profile = vehicleProfileQueryPort.findActiveByCode(command.vehicleProfile())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Hồ sơ phương tiện " + command.vehicleProfile() + " hiện không hoạt động."
                ));

        SnappedPoint originSnap = snapOrThrow(command.origin(), profile.id(), "điểm xuất phát");
        SnappedPoint destinationSnap = snapOrThrow(command.destination(), profile.id(), "điểm đích");
        Instant now = Instant.now(clock);

        ComputedPath directPath = computePathOrThrow(
                profile.id(),
                originSnap.nodeId(),
                destinationSnap.nodeId(),
                originSnap.snappedLocation(),
                destinationSnap.snappedLocation(),
                command.routeObjective(),
                command.viaStationIds().isEmpty()
        );

        if (!command.viaStationIds().isEmpty()) {
            return planTripViaRequestedStations(
                    command,
                    profile.id(),
                    originSnap,
                    destinationSnap,
                    directPath,
                    now
            );
        }

        VehicleEnergyProfile energy = command.vehicleEnergy();
        double directDistance = directPath.summary().distanceMeters();
        double directEnergyKwh = energyEstimator.estimateEnergyKwh(directDistance, energy);
        double directArrivalSoc = energyEstimator.socPercentAfterDistance(
                energy.currentSocPercent(),
                directDistance,
                energy
        );

        if (directArrivalSoc >= energy.minArrivalSocPercent()) {
            TripLeg singleLeg = new TripLeg(
                    1,
                    ORIGIN_LABEL,
                    DESTINATION_LABEL,
                    directDistance,
                    directPath.summary().durationSeconds(),
                    directEnergyKwh,
                    energy.currentSocPercent(),
                    directArrivalSoc,
                    command.includeGeometry() ? directPath.geometry() : null
            );

            return new EvTripPlan(
                    command.vehicleProfile(),
                    command.routeObjective(),
                    false,
                    directDistance,
                    directPath.summary().durationSeconds(),
                    0.0,
                    directPath.summary().durationSeconds(),
                    directEnergyKwh,
                    energy.currentSocPercent(),
                    directArrivalSoc,
                    List.of(singleLeg),
                    List.of(),
                    now
            );
        }

        return planTripWithChargingStops(
                command,
                profile.id(),
                originSnap,
                destinationSnap,
                directPath,
                now
        );
    }

    private EvTripPlan planTripViaRequestedStations(
            PlanEvTripCommand command,
            short vehicleProfileId,
            SnappedPoint originSnap,
            SnappedPoint destinationSnap,
            ComputedPath directPath,
            Instant now
    ) {
        List<StationReadCandidate> fetchedStations = stationReadModelQueryPort.findByIds(
                command.viaStationIds(),
                command.vehicleProfile()
        );

        Map<UUID, StationReadCandidate> stationById = new HashMap<>(fetchedStations.size());
        for (StationReadCandidate candidate : fetchedStations) {
            stationById.put(candidate.stationId(), candidate);
        }

        List<PreEvaluatedStation> orderedViaStations = new ArrayList<>(command.viaStationIds().size());
        for (UUID requestedId : command.viaStationIds()) {
            StationReadCandidate candidate = stationById.get(requestedId);
            if (candidate == null) {
                throw new DomainException(
                        RouteErrorCode.NO_SUITABLE_STATION_FOUND,
                        "Không tìm thấy trạm trung gian " + requestedId
                                + " hoặc trạm chưa có nút định tuyến cho phương tiện "
                                + command.vehicleProfile() + "."
                );
            }
            orderedViaStations.add(evaluateStationSnapshot(candidate, command, now));
        }

        VehicleEnergyProfile energy = command.vehicleEnergy();
        long currentNodeId = originSnap.nodeId();
        GeoPoint currentLocation = originSnap.snappedLocation();
        String currentLabel = ORIGIN_LABEL;
        double currentSoc = energy.currentSocPercent();

        List<TripLeg> legs = new ArrayList<>(orderedViaStations.size() + 1);
        List<PlannedChargingStop> chargingStops = new ArrayList<>(orderedViaStations.size());
        boolean feasible = true;
        String infeasibilityReason = null;

        for (PreEvaluatedStation viaStation : orderedViaStations) {
            StationReadCandidate chosen = viaStation.candidate();
            ComputedPath legPath = computePathOrThrow(
                    vehicleProfileId,
                    currentNodeId,
                    chosen.targetNodeId(),
                    currentLocation,
                    chosen.location(),
                    command.routeObjective(),
                    command.includeGeometry()
            );

            double legDistance = legPath.summary().distanceMeters();
            double legEnergy = energyEstimator.estimateEnergyKwh(legDistance, energy);
            double rawArrivalSoc = energyEstimator.rawSocPercentAfterDistance(currentSoc, legDistance, energy);
            double arrivalSoc = Math.max(0.0, rawArrivalSoc);

            if (feasible) {
                if (rawArrivalSoc <= 0.0) {
                    feasible = false;
                    infeasibilityReason = String.format(
                            Locale.ROOT,
                            "Không đủ pin để di chuyển tới trạm %s (ước tính hết pin trước khi đến trạm).",
                            chosen.name()
                    );
                } else if (arrivalSoc < energy.minArrivalSocPercent()) {
                    feasible = false;
                    infeasibilityReason = String.format(
                            Locale.ROOT,
                            "Pin khi tới trạm %s dự kiến chỉ còn %.1f%%, thấp hơn ngưỡng an toàn tối thiểu %.1f%%.",
                            chosen.name(),
                            arrivalSoc,
                            energy.minArrivalSocPercent()
                    );
                }
            }

            double departureSoc = Math.max(arrivalSoc, energy.targetChargeSocPercent());
            ChargingEstimate chargingEstimate = energyEstimator.estimateChargingSession(
                    arrivalSoc,
                    departureSoc,
                    chosen.maximumPowerKw(),
                    isBatterySwapOnly(chosen),
                    energy
            );

            legs.add(new TripLeg(
                    legs.size() + 1,
                    currentLabel,
                    chosen.name(),
                    legDistance,
                    legPath.summary().durationSeconds(),
                    legEnergy,
                    currentSoc,
                    arrivalSoc,
                    command.includeGeometry() ? legPath.geometry() : null
            ));

            EvaluatedStationCandidate evaluatedStop = new EvaluatedStationCandidate(
                    chosen,
                    viaStation.openingStatus(),
                    viaStation.effectivePrice(),
                    viaStation.availabilityState(),
                    viaStation.availabilityFreshness(),
                    legPath.summary()
            );

            chargingStops.add(new PlannedChargingStop(
                    chargingStops.size() + 1,
                    evaluatedStop,
                    arrivalSoc,
                    departureSoc,
                    chargingEstimate.energyAddedKwh(),
                    chargingEstimate.effectiveChargePowerKw(),
                    chargingEstimate.estimatedChargingSeconds(),
                    0.0,
                    List.of()
            ));

            currentNodeId = chosen.targetNodeId();
            currentLocation = chosen.location();
            currentLabel = chosen.name();
            currentSoc = departureSoc;
        }

        ComputedPath finalLegPath = computePathOrThrow(
                vehicleProfileId,
                currentNodeId,
                destinationSnap.nodeId(),
                currentLocation,
                destinationSnap.snappedLocation(),
                command.routeObjective(),
                command.includeGeometry()
        );

        double finalDistance = finalLegPath.summary().distanceMeters();
        double finalEnergy = energyEstimator.estimateEnergyKwh(finalDistance, energy);
        double rawFinalSoc = energyEstimator.rawSocPercentAfterDistance(currentSoc, finalDistance, energy);
        double finalArrivalSoc = Math.max(0.0, rawFinalSoc);

        if (feasible) {
            if (rawFinalSoc <= 0.0) {
                feasible = false;
                infeasibilityReason = String.format(
                        Locale.ROOT,
                        "Sau khi rời trạm %s với %.1f%% pin, xe không đủ pin để đi tới điểm đích.",
                        currentLabel,
                        currentSoc
                );
            } else if (finalArrivalSoc < energy.minArrivalSocPercent()) {
                feasible = false;
                infeasibilityReason = String.format(
                        Locale.ROOT,
                        "Sau khi rời trạm %s với %.1f%% pin, pin khi tới điểm đích dự kiến còn %.1f%% "
                                + "(thấp hơn ngưỡng an toàn tối thiểu %.1f%%).",
                        currentLabel,
                        currentSoc,
                        finalArrivalSoc,
                        energy.minArrivalSocPercent()
                );
            }
        }

        legs.add(new TripLeg(
                legs.size() + 1,
                currentLabel,
                DESTINATION_LABEL,
                finalDistance,
                finalLegPath.summary().durationSeconds(),
                finalEnergy,
                currentSoc,
                finalArrivalSoc,
                command.includeGeometry() ? finalLegPath.geometry() : null
        ));

        double totalViaDistance = legs.stream().mapToDouble(TripLeg::distanceMeters).sum();
        double totalDetourMeters = Math.max(0.0, totalViaDistance - directPath.summary().distanceMeters());

        if (chargingStops.size() == 1) {
            PlannedChargingStop first = chargingStops.getFirst();
            chargingStops.set(0, new PlannedChargingStop(
                    first.stopOrder(),
                    first.station(),
                    first.arrivalSocPercent(),
                    first.targetSocPercent(),
                    first.energyAddedKwh(),
                    first.estimatedChargePowerKw(),
                    first.estimatedChargingSeconds(),
                    totalDetourMeters,
                    first.scoreBreakdown()
            ));
        }

        return aggregateTripPlan(
                command,
                feasible,
                infeasibilityReason,
                legs,
                chargingStops,
                finalArrivalSoc,
                now
        );
    }

    private PreEvaluatedStation evaluateStationSnapshot(
            StationReadCandidate candidate,
            PlanEvTripCommand command,
            Instant now
    ) {
        OpeningStatus openingStatus = stationEvaluator.evaluateOpeningStatus(
                candidate.openingHoursKnown(),
                candidate.timezone(),
                candidate.openingPeriods(),
                now
        );
        ResolvedEffectivePrice effectivePrice = stationEvaluator.resolveEffectivePrice(
                candidate.priceRules(),
                command.stationFilters().priceType(),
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

        return new PreEvaluatedStation(
                candidate,
                openingStatus,
                effectivePrice,
                availabilityState,
                freshness
        );
    }

    private static boolean isBatterySwapOnly(StationReadCandidate candidate) {
        List<StationServiceType> types = candidate.serviceTypes();

        return !types.isEmpty()
                && types.contains(StationServiceType.BATTERY_SWAP)
                && !types.contains(StationServiceType.CAR_CHARGING)
                && !types.contains(StationServiceType.MOTORBIKE_CHARGING);
    }

    private EvTripPlan planTripWithChargingStops(
            PlanEvTripCommand command,
            short vehicleProfileId,
            SnappedPoint originSnap,
            SnappedPoint destinationSnap,
            ComputedPath directPath,
            Instant now
    ) {
        List<PreEvaluatedStation> corridorPool = loadEligibleCorridorStations(
                directPath.geometry(),
                command,
                now
        );
        if (corridorPool.isEmpty()) {
            throw new DomainException(
                    RouteErrorCode.UNREACHABLE_WITH_BATTERY,
                    "Không có trạm sạc/đổi pin phù hợp dọc hành lang tuyến để bổ sung năng lượng."
            );
        }

        VehicleEnergyProfile energy = command.vehicleEnergy();
        long currentNodeId = originSnap.nodeId();
        GeoPoint currentLocation = originSnap.snappedLocation();
        String currentLabel = ORIGIN_LABEL;
        double currentSoc = energy.currentSocPercent();
        double currentDirectDistance = directPath.summary().distanceMeters();

        Set<UUID> visitedStationIds = new HashSet<>();
        List<TripLeg> legs = new ArrayList<>();
        List<PlannedChargingStop> chargingStops = new ArrayList<>();

        while (chargingStops.size() < command.maxStops()) {
            EvTripPlanner.SelectedStopOption selectedStop = selectNextReachableStop(
                    vehicleProfileId,
                    currentNodeId,
                    currentLocation,
                    currentSoc,
                    destinationSnap.snappedLocation(),
                    currentDirectDistance,
                    corridorPool,
                    visitedStationIds,
                    command
            );

            StationReadCandidate chosen = selectedStop.station().candidate();
            ComputedPath legPath = computePathOrThrow(
                    vehicleProfileId,
                    currentNodeId,
                    chosen.targetNodeId(),
                    currentLocation,
                    chosen.location(),
                    command.routeObjective(),
                    command.includeGeometry()
            );

            double legDistance = legPath.summary().distanceMeters();
            double legEnergy = energyEstimator.estimateEnergyKwh(legDistance, energy);
            double arrivalSoc = energyEstimator.socPercentAfterDistance(currentSoc, legDistance, energy);

            legs.add(new TripLeg(
                    legs.size() + 1,
                    currentLabel,
                    chosen.name(),
                    legDistance,
                    legPath.summary().durationSeconds(),
                    legEnergy,
                    currentSoc,
                    arrivalSoc,
                    command.includeGeometry() ? legPath.geometry() : null
            ));

            chargingStops.add(new PlannedChargingStop(
                    chargingStops.size() + 1,
                    selectedStop.station(),
                    arrivalSoc,
                    selectedStop.targetSocPercent(),
                    selectedStop.chargingEstimate().energyAddedKwh(),
                    selectedStop.chargingEstimate().effectiveChargePowerKw(),
                    selectedStop.chargingEstimate().estimatedChargingSeconds(),
                    selectedStop.detourDistanceMeters(),
                    selectedStop.scoreBreakdown()
            ));

            visitedStationIds.add(chosen.stationId());
            currentNodeId = chosen.targetNodeId();
            currentLocation = chosen.location();
            currentLabel = chosen.name();
            currentSoc = selectedStop.targetSocPercent();

            ComputedPath remainingPath = computePathOrThrow(
                    vehicleProfileId,
                    currentNodeId,
                    destinationSnap.nodeId(),
                    currentLocation,
                    destinationSnap.snappedLocation(),
                    command.routeObjective(),
                    command.includeGeometry()
            );
            currentDirectDistance = remainingPath.summary().distanceMeters();
            double finalArrivalSoc = energyEstimator.socPercentAfterDistance(currentSoc, currentDirectDistance, energy);

            if (finalArrivalSoc >= energy.minArrivalSocPercent()) {
                double finalEnergy = energyEstimator.estimateEnergyKwh(currentDirectDistance, energy);
                legs.add(new TripLeg(
                        legs.size() + 1,
                        currentLabel,
                        DESTINATION_LABEL,
                        currentDirectDistance,
                        remainingPath.summary().durationSeconds(),
                        finalEnergy,
                        currentSoc,
                        finalArrivalSoc,
                        command.includeGeometry() ? remainingPath.geometry() : null
                ));

                return aggregateTripPlan(command, true, null, legs, chargingStops, finalArrivalSoc, now);
            }
        }

        throw new DomainException(
                RouteErrorCode.UNREACHABLE_WITH_BATTERY,
                "Không thể hoàn thành hành trình trong tối đa " + command.maxStops() + " điểm dừng sạc."
        );
    }

    private EvTripPlanner.SelectedStopOption selectNextReachableStop(
            short vehicleProfileId,
            long currentNodeId,
            GeoPoint currentLocation,
            double currentSoc,
            GeoPoint destination,
            double currentDirectDistance,
            List<PreEvaluatedStation> corridorPool,
            Set<UUID> visitedStationIds,
            PlanEvTripCommand command
    ) {
        double reserveSoc = energyEstimator.resolveStopReserveSocPercent(currentSoc, command.vehicleEnergy());
        double maxReachMeters = energyEstimator.maxReachableDistanceMeters(
                currentSoc,
                reserveSoc,
                command.vehicleEnergy()
        );

        List<PreEvaluatedStation> nearbyUnused = corridorPool.stream()
                .filter(s -> !visitedStationIds.contains(s.candidate().stationId()))
                .filter(s -> evTripPlanner.haversineMeters(currentLocation, s.candidate().location()) <= maxReachMeters)
                .limit(MAX_DIJKSTRA_STOP_CANDIDATES)
                .toList();

        if (nearbyUnused.isEmpty()) {
            throw new DomainException(RouteErrorCode.UNREACHABLE_WITH_BATTERY);
        }

        Set<Long> targetNodeIds = new LinkedHashSet<>(nearbyUnused.size());
        List<GeoPoint> boundPoints = new ArrayList<>(nearbyUnused.size() + 1);
        boundPoints.add(currentLocation);
        for (PreEvaluatedStation item : nearbyUnused) {
            targetNodeIds.add(item.candidate().targetNodeId());
            boundPoints.add(item.candidate().location());
        }

        BoundingBox bounds = boundingBoxCalculator.computeEnvelope(
                boundPoints,
                graphConfig.bboxInitialBufferDegrees()
        );
        Map<Long, NodeRouteCost> costs = roadGraphPort.computeOneToManyCosts(
                vehicleProfileId,
                currentNodeId,
                targetNodeIds,
                command.routeObjective(),
                bounds
        );
        if (costs.isEmpty()) {
            BoundingBox fallbackBounds = boundingBoxCalculator.computeEnvelope(
                    boundPoints,
                    graphConfig.bboxFallbackBufferDegrees()
            );
            costs = roadGraphPort.computeOneToManyCosts(
                    vehicleProfileId,
                    currentNodeId,
                    targetNodeIds,
                    command.routeObjective(),
                    fallbackBounds
            );
        }

        List<EvaluatedStationCandidate> reachable = new ArrayList<>();
        for (PreEvaluatedStation item : nearbyUnused) {
            NodeRouteCost cost = costs.get(item.candidate().targetNodeId());
            if (cost == null) {
                continue;
            }

            RouteSummary legSummary = new RouteSummary(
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
                    legSummary
            ));
        }

        return evTripPlanner.selectBestChargingStop(
                reachable,
                currentSoc,
                destination,
                currentDirectDistance,
                command.vehicleEnergy(),
                command.effectiveWeights()
        ).orElseThrow(() -> new DomainException(RouteErrorCode.UNREACHABLE_WITH_BATTERY));
    }

    private List<PreEvaluatedStation> loadEligibleCorridorStations(
            GeoLineString directGeometry,
            PlanEvTripCommand command,
            Instant now
    ) {
        List<StationReadCandidate> raw = stationReadModelQueryPort.findCandidatesAlongCorridor(
                directGeometry,
                command.vehicleProfile(),
                command.corridorBufferMeters(),
                command.stationFilters(),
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
                    command.stationFilters().priceType(),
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
                    command.stationFilters()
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
            RouteObjective objective,
            boolean includeGeometry
    ) {
        if (startNodeId == endNodeId) {
            GeoLineString line = includeGeometry ? new GeoLineString(List.of(startPoint, endPoint)) : null;
            return new ComputedPath(new RouteSummary(0.0, 0.0, 0), line, List.of());
        }

        BoundingBox initialBounds = boundingBoxCalculator.computeEnvelope(
                startPoint,
                endPoint,
                graphConfig.bboxInitialBufferDegrees()
        );
        Optional<ComputedPath> initial = roadGraphPort.findShortestPath(
                vehicleProfileId, startNodeId, endNodeId, objective, initialBounds, includeGeometry, false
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
                vehicleProfileId, startNodeId, endNodeId, objective, fallbackBounds, includeGeometry, false
        ).orElseThrow(() -> new DomainException(RouteErrorCode.ROUTE_NOT_FOUND));
    }

    private static EvTripPlan aggregateTripPlan(
            PlanEvTripCommand command,
            boolean feasible,
            String infeasibilityReason,
            List<TripLeg> legs,
            List<PlannedChargingStop> stops,
            double finalArrivalSoc,
            Instant generatedAt
    ) {
        double totalDistance = legs.stream().mapToDouble(TripLeg::distanceMeters).sum();
        double totalDrivingSeconds = legs.stream().mapToDouble(TripLeg::durationSeconds).sum();
        double totalEnergy = legs.stream().mapToDouble(TripLeg::energyConsumedKwh).sum();
        double totalChargingSeconds = stops.stream().mapToDouble(PlannedChargingStop::estimatedChargingSeconds).sum();

        return new EvTripPlan(
                command.vehicleProfile(),
                command.routeObjective(),
                feasible,
                infeasibilityReason,
                !stops.isEmpty(),
                totalDistance,
                totalDrivingSeconds,
                totalChargingSeconds,
                totalDrivingSeconds + totalChargingSeconds,
                totalEnergy,
                command.vehicleEnergy().currentSocPercent(),
                finalArrivalSoc,
                legs,
                stops,
                generatedAt
        );
    }

    private record PreEvaluatedStation(
            StationReadCandidate candidate,
            OpeningStatus openingStatus,
            ResolvedEffectivePrice effectivePrice,
            AvailabilityState availabilityState,
            AvailabilityFreshness availabilityFreshness
    ) {
    }
}

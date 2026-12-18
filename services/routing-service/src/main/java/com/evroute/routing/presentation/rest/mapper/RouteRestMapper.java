package com.evroute.routing.presentation.rest.mapper;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.application.dto.FindCorridorStationsCommand;
import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;
import com.evroute.routing.domain.model.entity.CorridorStationsResult;
import com.evroute.routing.domain.model.entity.EvTripPlan;
import com.evroute.routing.domain.model.entity.PlannedChargingStop;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.entity.TripLeg;
import com.evroute.routing.domain.model.projection.CorridorStationOption;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.RouteStep;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import com.evroute.routing.presentation.rest.dto.request.BestStationRouteRequest;
import com.evroute.routing.presentation.rest.dto.request.CorridorStationsRequest;
import com.evroute.routing.presentation.rest.dto.request.EvTripPlanRequest;
import com.evroute.routing.presentation.rest.dto.request.GeoPointRequest;
import com.evroute.routing.presentation.rest.dto.request.PointToPointRouteRequest;
import com.evroute.routing.presentation.rest.dto.request.RankingWeightsRequest;
import com.evroute.routing.presentation.rest.dto.request.StationCandidateFilterRequest;
import com.evroute.routing.presentation.rest.dto.request.StationRankingPreferenceRequest;
import com.evroute.routing.presentation.rest.dto.request.VehicleEnergyProfileRequest;
import com.evroute.routing.presentation.rest.dto.response.BestStationRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.CorridorStationOptionResponse;
import com.evroute.routing.presentation.rest.dto.response.CorridorStationsResponse;
import com.evroute.routing.presentation.rest.dto.response.CriterionScoreResponse;
import com.evroute.routing.presentation.rest.dto.response.EvTripPlanResponse;
import com.evroute.routing.presentation.rest.dto.response.GeoJsonLineStringResponse;
import com.evroute.routing.presentation.rest.dto.response.GeoPointResponse;
import com.evroute.routing.presentation.rest.dto.response.PlannedChargingStopResponse;
import com.evroute.routing.presentation.rest.dto.response.PointToPointRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.RankedStationRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.RankingWeightsResponse;
import com.evroute.routing.presentation.rest.dto.response.RouteStepResponse;
import com.evroute.routing.presentation.rest.dto.response.RouteSummaryResponse;
import com.evroute.routing.presentation.rest.dto.response.SnappedPointResponse;
import com.evroute.routing.presentation.rest.dto.response.StationCandidateSnapshotResponse;
import com.evroute.routing.presentation.rest.dto.response.TripLegResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RouteRestMapper {

    private static final String GEOJSON_LINE_STRING_TYPE = "LineString";

    public ComputePointToPointRouteCommand toCommand(PointToPointRouteRequest request) {
        RouteObjective objective = request.objective() != null ? request.objective() : RouteObjective.FASTEST;
        boolean includeGeometry = request.includeGeometry() == null || request.includeGeometry();
        boolean includeSteps = Boolean.TRUE.equals(request.includeSteps());

        return new ComputePointToPointRouteCommand(
                toGeoPoint(request.origin()),
                toGeoPoint(request.destination()),
                request.vehicleProfile(),
                objective,
                includeGeometry,
                includeSteps
        );
    }

    public FindBestStationRouteCommand toBestStationCommand(BestStationRouteRequest request) {
        RouteObjective objective = request.routeObjective() != null ? request.routeObjective() : RouteObjective.FASTEST;
        int searchRadius = request.searchRadiusMeters() != null
                ? request.searchRadiusMeters()
                : FindBestStationRouteCommand.DEFAULT_RADIUS_METERS;
        int maxCandidates = request.maxCandidates() != null
                ? request.maxCandidates()
                : FindBestStationRouteCommand.DEFAULT_MAX_CANDIDATES;
        int limit = request.limit() != null
                ? request.limit()
                : FindBestStationRouteCommand.DEFAULT_RECOMMENDATIONS_LIMIT;
        boolean includeGeometry = request.includeGeometry() == null || request.includeGeometry();

        StationCandidateFilter filter = toStationCandidateFilter(request.filters());
        RankingWeights weights = toEffectiveRankingWeights(request.ranking());

        return new FindBestStationRouteCommand(
                toGeoPoint(request.origin()),
                request.vehicleProfile(),
                objective,
                searchRadius,
                maxCandidates,
                limit,
                includeGeometry,
                filter,
                weights
        );
    }

    public PlanEvTripCommand toPlanEvTripCommand(EvTripPlanRequest request) {
        RouteObjective objective = request.routeObjective() != null ? request.routeObjective() : RouteObjective.FASTEST;
        int corridorBuffer = request.corridorBufferMeters() != null
                ? request.corridorBufferMeters()
                : PlanEvTripCommand.DEFAULT_CORRIDOR_BUFFER_METERS;
        int maxStops = request.maxStops() != null ? request.maxStops() : PlanEvTripCommand.DEFAULT_MAX_STOPS;
        boolean includeGeometry = request.includeGeometry() == null || request.includeGeometry();

        return new PlanEvTripCommand(
                toGeoPoint(request.origin()),
                toGeoPoint(request.destination()),
                request.vehicleProfile(),
                objective,
                toVehicleEnergyProfile(request.vehicleEnergy()),
                corridorBuffer,
                maxStops,
                includeGeometry,
                toStationCandidateFilter(request.stationFilters()),
                toEffectiveRankingWeights(request.ranking()),
                request.viaStationIds()
        );
    }

    public FindCorridorStationsCommand toCorridorStationsCommand(CorridorStationsRequest request) {
        RouteObjective objective = request.routeObjective() != null ? request.routeObjective() : RouteObjective.FASTEST;
        int corridorBuffer = request.corridorBufferMeters() != null
                ? request.corridorBufferMeters()
                : FindCorridorStationsCommand.DEFAULT_CORRIDOR_BUFFER_METERS;
        int limit = request.limit() != null
                ? request.limit()
                : FindCorridorStationsCommand.DEFAULT_LIMIT;
        boolean includeBaseGeometry = Boolean.TRUE.equals(request.includeBaseRouteGeometry());

        return new FindCorridorStationsCommand(
                toGeoPoint(request.origin()),
                toGeoPoint(request.destination()),
                request.vehicleProfile(),
                objective,
                corridorBuffer,
                request.maxDetourMeters(),
                limit,
                includeBaseGeometry,
                toStationCandidateFilter(request.filters())
        );
    }

    public VehicleEnergyProfile toVehicleEnergyProfile(VehicleEnergyProfileRequest request) {
        double minArrivalSoc = request.minArrivalSocPercent() != null
                ? request.minArrivalSocPercent()
                : VehicleEnergyProfile.DEFAULT_MIN_ARRIVAL_SOC;
        double targetChargeSoc = request.targetChargeSocPercent() != null
                ? request.targetChargeSocPercent()
                : VehicleEnergyProfile.DEFAULT_TARGET_CHARGE_SOC;

        return new VehicleEnergyProfile(
                request.batteryCapacityKwh(),
                request.currentSocPercent(),
                minArrivalSoc,
                targetChargeSoc,
                request.consumptionKwhPer100Km(),
                request.maxVehicleChargePowerKw()
        );
    }

    public StationCandidateFilter toStationCandidateFilter(StationCandidateFilterRequest request) {
        if (request == null) {
            return StationCandidateFilter.defaults();
        }

        return new StationCandidateFilter(
                request.serviceTypes(),
                request.connectorTypeCodes(),
                request.currentTypes(),
                request.minPowerKw(),
                request.priceType(),
                request.maxPriceAmount(),
                request.openNow() == null || request.openNow(),
                request.includeUnknownOpeningHours() == null || request.includeUnknownOpeningHours(),
                Boolean.TRUE.equals(request.requireKnownAvailability()),
                request.minAvailablePorts(),
                request.excludeLowConfidenceCoordinates() == null || request.excludeLowConfidenceCoordinates(),
                Boolean.TRUE.equals(request.bookableOnly())
        );
    }

    public RankingWeights toEffectiveRankingWeights(StationRankingPreferenceRequest ranking) {
        if (ranking == null) {
            return RankingWeights.resolve(null, null);
        }

        RankingWeights customWeights = toRankingWeights(ranking.weights());

        return RankingWeights.resolve(ranking.priorityPreset(), customWeights);
    }

    public PointToPointRouteResponse toPointToPointResponse(PointToPointRoute route) {
        return new PointToPointRouteResponse(
                route.vehicleProfile(),
                route.objective(),
                toSnappedPointResponse(route.originSnap()),
                toSnappedPointResponse(route.destinationSnap()),
                toRouteSummaryResponse(route.summary()),
                toGeoJsonLineStringResponse(route.geometry()),
                route.steps().stream().map(this::toRouteStepResponse).toList(),
                route.generatedAt()
        );
    }

    public BestStationRouteResponse toBestStationResponse(BestStationRouteResult result) {
        return new BestStationRouteResponse(
                result.vehicleProfile(),
                result.routeObjective(),
                toSnappedPointResponse(result.originSnap()),
                toRankingWeightsResponse(result.effectiveWeights()),
                result.evaluatedCandidateCount(),
                result.recommendations().stream().map(this::toRankedStationRouteResponse).toList(),
                result.generatedAt()
        );
    }

    public EvTripPlanResponse toEvTripPlanResponse(EvTripPlan plan) {
        return new EvTripPlanResponse(
                plan.vehicleProfile(),
                plan.routeObjective(),
                plan.feasible(),
                plan.infeasibilityReason(),
                plan.chargingRequired(),
                roundOneDecimal(plan.totalDistanceMeters()),
                roundOneDecimal(plan.totalDrivingSeconds()),
                roundOneDecimal(plan.totalChargingSeconds()),
                roundOneDecimal(plan.totalTripSeconds()),
                roundTwoDecimals(plan.estimatedTotalEnergyKwh()),
                roundOneDecimal(plan.startingSocPercent()),
                roundOneDecimal(plan.estimatedFinalArrivalSocPercent()),
                plan.legs().stream().map(this::toTripLegResponse).toList(),
                plan.chargingStops().stream().map(this::toPlannedChargingStopResponse).toList(),
                plan.generatedAt()
        );
    }

    public CorridorStationsResponse toCorridorStationsResponse(CorridorStationsResult result) {
        return new CorridorStationsResponse(
                result.vehicleProfile(),
                result.routeObjective(),
                toSnappedPointResponse(result.originSnap()),
                toSnappedPointResponse(result.destinationSnap()),
                toRouteSummaryResponse(result.baseRouteSummary()),
                toGeoJsonLineStringResponse(result.baseRouteGeometry()),
                result.corridorBufferMeters(),
                result.evaluatedCandidateCount(),
                result.stations().stream().map(this::toCorridorStationOptionResponse).toList(),
                result.generatedAt()
        );
    }

    public CorridorStationOptionResponse toCorridorStationOptionResponse(CorridorStationOption option) {
        return new CorridorStationOptionResponse(
                option.rank(),
                toStationCandidateSnapshotResponse(option.evaluatedCandidate()),
                roundOneDecimal(option.distanceFromOriginMeters()),
                roundOneDecimal(option.durationFromOriginSeconds()),
                roundOneDecimal(option.distanceToDestinationMeters()),
                roundOneDecimal(option.durationToDestinationSeconds()),
                roundOneDecimal(option.detourDistanceMeters()),
                roundOneDecimal(option.detourDurationSeconds())
        );
    }

    public TripLegResponse toTripLegResponse(TripLeg leg) {
        return new TripLegResponse(
                leg.legIndex(),
                leg.fromLabel(),
                leg.toLabel(),
                roundOneDecimal(leg.distanceMeters()),
                roundOneDecimal(leg.durationSeconds()),
                roundTwoDecimals(leg.energyConsumedKwh()),
                roundOneDecimal(leg.departureSocPercent()),
                roundOneDecimal(leg.arrivalSocPercent()),
                toGeoJsonLineStringResponse(leg.geometry())
        );
    }

    public PlannedChargingStopResponse toPlannedChargingStopResponse(PlannedChargingStop stop) {
        return new PlannedChargingStopResponse(
                stop.stopOrder(),
                toStationCandidateSnapshotResponse(stop.station()),
                roundOneDecimal(stop.arrivalSocPercent()),
                roundOneDecimal(stop.targetSocPercent()),
                roundTwoDecimals(stop.energyAddedKwh()),
                roundOneDecimal(stop.estimatedChargePowerKw()),
                roundOneDecimal(stop.estimatedChargingSeconds()),
                roundOneDecimal(stop.detourDistanceMeters()),
                stop.scoreBreakdown().stream().map(this::toCriterionScoreResponse).toList()
        );
    }

    public RankedStationRouteResponse toRankedStationRouteResponse(RankedStationRoute item) {
        return new RankedStationRouteResponse(
                item.rank(),
                roundFourDecimals(item.totalScore()),
                item.scoreBreakdown().stream().map(this::toCriterionScoreResponse).toList(),
                toStationCandidateSnapshotResponse(item.evaluatedCandidate()),
                toRouteSummaryResponse(item.route()),
                toGeoJsonLineStringResponse(item.geometry())
        );
    }

    public StationCandidateSnapshotResponse toStationCandidateSnapshotResponse(EvaluatedStationCandidate evaluated) {
        StationReadCandidate station = evaluated.candidate();
        ResolvedEffectivePrice price = evaluated.effectivePrice();

        return new StationCandidateSnapshotResponse(
                station.stationId(),
                station.name(),
                station.address(),
                toGeoPointResponse(station.location()),
                station.status(),
                station.bookable(),
                station.serviceTypes(),
                station.connectorTypeCodes(),
                station.currentTypes(),
                station.maximumPowerKw() != null ? station.maximumPowerKw().doubleValue() : null,
                evaluated.openingStatus(),
                price != null ? price.priceType() : null,
                price != null ? price.amount().doubleValue() : null,
                price != null ? price.currency() : null,
                evaluated.availabilityState(),
                evaluated.availabilityFreshness(),
                station.totalAvailablePorts(),
                station.totalReadyBatteries(),
                station.availabilityObservedAt()
        );
    }

    public CriterionScoreResponse toCriterionScoreResponse(CriterionScore score) {
        return new CriterionScoreResponse(
                score.criterion(),
                roundFourDecimals(score.weight()),
                score.rawValue() != null ? roundTwoDecimals(score.rawValue()) : null,
                roundFourDecimals(score.normalizedScore()),
                roundFourDecimals(score.weightedScore()),
                score.dataStatus()
        );
    }

    public RankingWeightsResponse toRankingWeightsResponse(RankingWeights weights) {
        return new RankingWeightsResponse(
                roundFourDecimals(weights.distance()),
                roundFourDecimals(weights.travelTime()),
                roundFourDecimals(weights.price()),
                roundFourDecimals(weights.power()),
                roundFourDecimals(weights.availability())
        );
    }

    public GeoPoint toGeoPoint(GeoPointRequest request) {
        return new GeoPoint(request.latitude(), request.longitude());
    }

    public GeoPointResponse toGeoPointResponse(GeoPoint point) {
        return new GeoPointResponse(point.latitude(), point.longitude());
    }

    public SnappedPointResponse toSnappedPointResponse(SnappedPoint snappedPoint) {
        return new SnappedPointResponse(
                toGeoPointResponse(snappedPoint.requestedLocation()),
                toGeoPointResponse(snappedPoint.snappedLocation()),
                snappedPoint.nodeId(),
                roundOneDecimal(snappedPoint.snapDistanceMeters())
        );
    }

    public RouteSummaryResponse toRouteSummaryResponse(RouteSummary summary) {
        return new RouteSummaryResponse(
                roundOneDecimal(summary.distanceMeters()),
                roundOneDecimal(summary.durationSeconds()),
                summary.edgeCount()
        );
    }

    public RouteStepResponse toRouteStepResponse(RouteStep step) {
        return new RouteStepResponse(
                step.sequence(),
                step.edgeId(),
                step.roadName(),
                step.roadRef(),
                roundOneDecimal(step.distanceMeters()),
                roundOneDecimal(step.durationSeconds()),
                step.bridge(),
                step.tunnel()
        );
    }

    public GeoJsonLineStringResponse toGeoJsonLineStringResponse(GeoLineString geometry) {
        if (geometry == null) {
            return null;
        }

        List<List<Double>> coordinates = geometry.points().stream()
                .map(point -> List.of(point.longitude(), point.latitude()))
                .toList();

        return new GeoJsonLineStringResponse(GEOJSON_LINE_STRING_TYPE, coordinates);
    }

    private static RankingWeights toRankingWeights(RankingWeightsRequest request) {
        if (request == null) {
            return null;
        }

        return new RankingWeights(
                request.distance() != null ? request.distance() : 0.0,
                request.travelTime() != null ? request.travelTime() : 0.0,
                request.price() != null ? request.price() : 0.0,
                request.power() != null ? request.power() : 0.0,
                request.availability() != null ? request.availability() : 0.0
        );
    }

    private static double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static double roundFourDecimals(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}

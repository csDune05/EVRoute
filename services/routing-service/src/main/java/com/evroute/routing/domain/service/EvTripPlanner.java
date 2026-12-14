package com.evroute.routing.domain.service;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.valueobject.ChargingEstimate;
import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EvTripPlanner {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final double ROAD_CIRCUITY_FACTOR = 1.25;

    private final EnergyConsumptionEstimator energyEstimator;
    private final MultiCriteriaStationScorer stationScorer;

    public EvTripPlanner(
            EnergyConsumptionEstimator energyEstimator,
            MultiCriteriaStationScorer stationScorer
    ) {
        this.energyEstimator = energyEstimator;
        this.stationScorer = stationScorer;
    }

    public Optional<SelectedStopOption> selectBestChargingStop(
            List<EvaluatedStationCandidate> reachableCandidates,
            double currentSocPercent,
            GeoPoint destination,
            double currentDirectDistanceMeters,
            VehicleEnergyProfile energyProfile,
            RankingWeights effectiveWeights
    ) {
        if (reachableCandidates == null || reachableCandidates.isEmpty()) {
            return Optional.empty();
        }

        double reserveSoc = energyEstimator.resolveStopReserveSocPercent(currentSocPercent, energyProfile);
        List<CandidateEvaluation> feasible = new ArrayList<>();

        for (EvaluatedStationCandidate candidate : reachableCandidates) {
            double legDistance = candidate.route().distanceMeters();
            double arrivalSoc = energyEstimator.socPercentAfterDistance(currentSocPercent, legDistance, energyProfile);
            if (arrivalSoc + 1e-6 < reserveSoc) {
                continue;
            }

            double estRemainingMeters = estimateRoadDistanceMeters(candidate.candidate().location(), destination);
            double detourMeters = Math.max(0.0, legDistance + estRemainingMeters - currentDirectDistanceMeters);
            boolean swapOnly = isBatterySwapOnly(candidate.candidate().serviceTypes());
            ChargingEstimate chargeEstimate = energyEstimator.estimateChargingSession(
                    arrivalSoc,
                    energyProfile.targetChargeSocPercent(),
                    candidate.candidate().maximumPowerKw(),
                    swapOnly,
                    energyProfile
            );

            RouteSummary combinedCost = new RouteSummary(
                    detourMeters,
                    candidate.route().durationSeconds() + chargeEstimate.estimatedChargingSeconds(),
                    candidate.route().edgeCount()
            );
            EvaluatedStationCandidate scoredView = new EvaluatedStationCandidate(
                    candidate.candidate(),
                    candidate.openingStatus(),
                    candidate.effectivePrice(),
                    candidate.availabilityState(),
                    candidate.availabilityFreshness(),
                    combinedCost
            );

            feasible.add(new CandidateEvaluation(
                    candidate,
                    scoredView,
                    arrivalSoc,
                    chargeEstimate,
                    detourMeters,
                    estRemainingMeters
            ));
        }

        if (feasible.isEmpty()) {
            return Optional.empty();
        }

        List<CandidateEvaluation> forwardProgress = feasible.stream()
                .filter(c -> c.estRemainingMeters() < currentDirectDistanceMeters)
                .toList();
        List<CandidateEvaluation> pool = forwardProgress.isEmpty() ? feasible : forwardProgress;

        List<EvaluatedStationCandidate> toScore = pool.stream()
                .map(CandidateEvaluation::scoredView)
                .toList();
        List<RankedStationRoute> ranked = stationScorer.rank(toScore, effectiveWeights);
        RankedStationRoute winner = ranked.getFirst();

        CandidateEvaluation matched = pool.stream()
                .filter(c -> c.original().candidate().stationId()
                        .equals(winner.evaluatedCandidate().candidate().stationId()))
                .findFirst()
                .orElseThrow();

        double targetSoc = Math.max(matched.arrivalSoc(), energyProfile.targetChargeSocPercent());

        return Optional.of(new SelectedStopOption(
                matched.original(),
                matched.arrivalSoc(),
                targetSoc,
                matched.chargeEstimate(),
                matched.detourMeters(),
                winner.scoreBreakdown()
        ));
    }

    public double estimateRoadDistanceMeters(GeoPoint from, GeoPoint to) {
        return haversineMeters(from, to) * ROAD_CIRCUITY_FACTOR;
    }

    public double haversineMeters(GeoPoint from, GeoPoint to) {
        double lat1 = Math.toRadians(from.latitude());
        double lat2 = Math.toRadians(to.latitude());
        double deltaLat = Math.toRadians(to.latitude() - from.latitude());
        double deltaLon = Math.toRadians(to.longitude() - from.longitude());

        double sinLat = Math.sin(deltaLat / 2.0);
        double sinLon = Math.sin(deltaLon / 2.0);
        double a = sinLat * sinLat + Math.cos(lat1) * Math.cos(lat2) * sinLon * sinLon;
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));

        return EARTH_RADIUS_METERS * c;
    }

    private static boolean isBatterySwapOnly(List<StationServiceType> serviceTypes) {
        return serviceTypes.size() == 1 && serviceTypes.contains(StationServiceType.BATTERY_SWAP);
    }

    private record CandidateEvaluation(
            EvaluatedStationCandidate original,
            EvaluatedStationCandidate scoredView,
            double arrivalSoc,
            ChargingEstimate chargeEstimate,
            double detourMeters,
            double estRemainingMeters
    ) {
    }

    public record SelectedStopOption(
            EvaluatedStationCandidate station,
            double arrivalSocPercent,
            double targetSocPercent,
            ChargingEstimate chargingEstimate,
            double detourDistanceMeters,
            List<CriterionScore> scoreBreakdown
    ) {
    }
}

package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record EvTripPlan(
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        boolean feasible,
        String infeasibilityReason,
        boolean chargingRequired,
        double totalDistanceMeters,
        double totalDrivingSeconds,
        double totalChargingSeconds,
        double totalTripSeconds,
        double estimatedTotalEnergyKwh,
        double startingSocPercent,
        double estimatedFinalArrivalSocPercent,
        List<TripLeg> legs,
        List<PlannedChargingStop> chargingStops,
        Instant generatedAt
) {

    public EvTripPlan {
        Objects.requireNonNull(vehicleProfile, "vehicleProfile must not be null");
        Objects.requireNonNull(routeObjective, "routeObjective must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        infeasibilityReason = (infeasibilityReason == null || infeasibilityReason.isBlank())
                ? null
                : infeasibilityReason.trim();
        legs = legs == null ? List.of() : List.copyOf(legs);
        chargingStops = chargingStops == null ? List.of() : List.copyOf(chargingStops);
    }

    public EvTripPlan(
            VehicleProfileCode vehicleProfile,
            RouteObjective routeObjective,
            boolean chargingRequired,
            double totalDistanceMeters,
            double totalDrivingSeconds,
            double totalChargingSeconds,
            double totalTripSeconds,
            double estimatedTotalEnergyKwh,
            double startingSocPercent,
            double estimatedFinalArrivalSocPercent,
            List<TripLeg> legs,
            List<PlannedChargingStop> chargingStops,
            Instant generatedAt
    ) {
        this(
                vehicleProfile,
                routeObjective,
                true,
                null,
                chargingRequired,
                totalDistanceMeters,
                totalDrivingSeconds,
                totalChargingSeconds,
                totalTripSeconds,
                estimatedTotalEnergyKwh,
                startingSocPercent,
                estimatedFinalArrivalSocPercent,
                legs,
                chargingStops,
                generatedAt
        );
    }
}

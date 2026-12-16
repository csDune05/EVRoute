package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Kế hoạch hành trình EV đầy đủ gồm các chặng di chuyển và điểm dừng sạc (nếu cần)")
public record EvTripPlanResponse(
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
        List<TripLegResponse> legs,
        List<PlannedChargingStopResponse> chargingStops,
        Instant generatedAt
) {
}

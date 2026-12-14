package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Thông tin một điểm dừng sạc/đổi pin được lập kế hoạch dọc hành trình")
public record PlannedChargingStopResponse(
        int stopOrder,
        StationCandidateSnapshotResponse station,
        double arrivalSocPercent,
        double targetSocPercent,
        double energyAddedKwh,
        double estimatedChargePowerKw,
        double estimatedChargingSeconds,
        double detourDistanceMeters,
        List<CriterionScoreResponse> scoreBreakdown
) {
}

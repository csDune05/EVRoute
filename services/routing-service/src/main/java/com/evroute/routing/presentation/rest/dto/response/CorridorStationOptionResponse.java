package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Một trạm sạc/đổi pin dọc hành lang tuyến kèm độ lệch quãng đường và thời gian thực tế")
public record CorridorStationOptionResponse(
        int rank,
        StationCandidateSnapshotResponse station,
        double distanceFromOriginMeters,
        double durationFromOriginSeconds,
        double distanceToDestinationMeters,
        double durationToDestinationSeconds,
        double detourDistanceMeters,
        double detourDurationSeconds
) {
}

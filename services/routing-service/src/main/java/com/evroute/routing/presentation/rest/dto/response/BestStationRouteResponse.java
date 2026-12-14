package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Kết quả tìm và xếp hạng tuyến đường tới các trạm tốt nhất đa tiêu chí")
public record BestStationRouteResponse(
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        SnappedPointResponse originSnap,
        RankingWeightsResponse effectiveWeights,
        int evaluatedCandidateCount,
        List<RankedStationRouteResponse> recommendations,
        Instant generatedAt
) {
}

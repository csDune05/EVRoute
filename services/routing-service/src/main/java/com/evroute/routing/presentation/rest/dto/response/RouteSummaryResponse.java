package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tổng quan khoảng cách và thời gian di chuyển của tuyến đường")
public record RouteSummaryResponse(
        @Schema(description = "Tổng chiều dài tuyến đường (mét)", example = "10963.9")
        double distanceMeters,
        @Schema(description = "Thời gian di chuyển ước tính theo tốc độ thực tế (giây)", example = "808.5")
        double durationSeconds,
        @Schema(description = "Số đoạn đường (edges) đi qua", example = "196")
        int edgeCount
) {
}

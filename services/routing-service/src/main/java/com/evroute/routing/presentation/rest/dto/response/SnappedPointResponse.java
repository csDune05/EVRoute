package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin nút đường được snap từ tọa độ người dùng")
public record SnappedPointResponse(
        @Schema(description = "Tọa độ gốc người dùng yêu cầu")
        GeoPointResponse requestedLocation,
        @Schema(description = "Tọa độ nút đường gần nhất thuộc cụm liên thông chính")
        GeoPointResponse snappedLocation,
        @Schema(description = "ID nút đường trong routing.road_node", example = "522868")
        long nodeId,
        @Schema(description = "Khoảng cách snap từ tọa độ yêu cầu tới nút đường (mét)", example = "30.4")
        double snapDistanceMeters
) {
}

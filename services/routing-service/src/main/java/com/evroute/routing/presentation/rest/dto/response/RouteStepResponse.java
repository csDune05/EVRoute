package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết một đoạn đường trên lộ trình")
public record RouteStepResponse(
        @Schema(description = "Thứ tự đoạn đường (bắt đầu từ 1)", example = "1")
        int sequence,
        @Schema(description = "ID cạnh đường trong routing.road_edge", example = "108514")
        long edgeId,
        @Schema(description = "Tên đường (có thể null nếu OSM không có tên)", example = "Phố Tràng Thi")
        String roadName,
        @Schema(description = "Ký hiệu tuyến đường (QL, ĐT...)", example = "QL32")
        String roadRef,
        @Schema(description = "Chiều dài đoạn đường (mét)", example = "142.5")
        double distanceMeters,
        @Schema(description = "Thời gian di chuyển ước tính trên đoạn đường (giây)", example = "14.3")
        double durationSeconds,
        @Schema(description = "Đoạn đường có đi qua cầu hay không", example = "false")
        boolean bridge,
        @Schema(description = "Đoạn đường có đi qua hầm hay không", example = "false")
        boolean tunnel
) {
}

package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Bộ trọng số thực tế đã được chuẩn hóa về tổng 1.0")
public record RankingWeightsResponse(
        @Schema(description = "Trọng số khoảng cách", example = "0.25")
        double distance,
        @Schema(description = "Trọng số thời gian di chuyển", example = "0.30")
        double travelTime,
        @Schema(description = "Trọng số giá hiện hành", example = "0.15")
        double price,
        @Schema(description = "Trọng số công suất sạc", example = "0.15")
        double power,
        @Schema(description = "Trọng số mức độ sẵn sàng (cổng trống / pin sẵn sàng)", example = "0.15")
        double availability
) {
}

package com.evroute.routing.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

@Schema(description = "Trọng số không âm cho từng tiêu chí (tự chuẩn hóa về tổng 1.0)")
public record RankingWeightsRequest(
        @DecimalMin(value = "0.0", message = "trọng số distance phải nằm trong [0, 1]")
        @DecimalMax(value = "1.0", message = "trọng số distance phải nằm trong [0, 1]")
        @Schema(description = "Trọng số khoảng cách di chuyển", example = "0.25")
        Double distance,

        @DecimalMin(value = "0.0", message = "trọng số travelTime phải nằm trong [0, 1]")
        @DecimalMax(value = "1.0", message = "trọng số travelTime phải nằm trong [0, 1]")
        @Schema(description = "Trọng số thời gian di chuyển (ETA)", example = "0.30")
        Double travelTime,

        @DecimalMin(value = "0.0", message = "trọng số price phải nằm trong [0, 1]")
        @DecimalMax(value = "1.0", message = "trọng số price phải nằm trong [0, 1]")
        @Schema(description = "Trọng số mức giá hiện hành", example = "0.15")
        Double price,

        @DecimalMin(value = "0.0", message = "trọng số power phải nằm trong [0, 1]")
        @DecimalMax(value = "1.0", message = "trọng số power phải nằm trong [0, 1]")
        @Schema(description = "Trọng số công suất sạc tối đa", example = "0.15")
        Double power,

        @DecimalMin(value = "0.0", message = "trọng số availability phải nằm trong [0, 1]")
        @DecimalMax(value = "1.0", message = "trọng số availability phải nằm trong [0, 1]")
        @Schema(description = "Trọng số số cổng trống / pin sẵn sàng", example = "0.15")
        Double availability
) {
}

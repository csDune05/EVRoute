package com.evroute.routing.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Tọa độ địa lý theo chuẩn WGS84 (EPSG:4326)")
public record GeoPointRequest(
        @NotNull(message = "vĩ độ không được để trống")
        @DecimalMin(value = "-90.0", message = "vĩ độ phải nằm trong khoảng [-90, 90]")
        @DecimalMax(value = "90.0", message = "vĩ độ phải nằm trong khoảng [-90, 90]")
        @Schema(description = "Vĩ độ (latitude)", example = "21.028511", requiredMode = Schema.RequiredMode.REQUIRED)
        Double latitude,

        @NotNull(message = "kinh độ không được để trống")
        @DecimalMin(value = "-180.0", message = "kinh độ phải nằm trong khoảng [-180, 180]")
        @DecimalMax(value = "180.0", message = "kinh độ phải nằm trong khoảng [-180, 180]")
        @Schema(description = "Kinh độ (longitude)", example = "105.854165", requiredMode = Schema.RequiredMode.REQUIRED)
        Double longitude
) {
}

package com.evroute.charging.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Tọa độ địa lý WGS84 của trạm.")
public record GeoPointRequest(
        @NotNull(message = "vĩ độ không được để trống")
        @DecimalMin(value = "-90.0", message = "vĩ độ phải nằm trong khoảng [-90, 90]")
        @DecimalMax(value = "90.0", message = "vĩ độ phải nằm trong khoảng [-90, 90]")
        @Schema(description = "Vĩ độ WGS84.", example = "21.028915")
        Double latitude,

        @NotNull(message = "kinh độ không được để trống")
        @DecimalMin(value = "-180.0", message = "kinh độ phải nằm trong khoảng [-180, 180]")
        @DecimalMax(value = "180.0", message = "kinh độ phải nằm trong khoảng [-180, 180]")
        @Schema(description = "Kinh độ WGS84.", example = "105.768112")
        Double longitude
) {
}

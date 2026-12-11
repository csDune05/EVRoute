package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tọa độ địa lý WGS84")
public record GeoPointResponse(
        @Schema(description = "Vĩ độ", example = "21.028511")
        double latitude,
        @Schema(description = "Kinh độ", example = "105.854165")
        double longitude
) {
}

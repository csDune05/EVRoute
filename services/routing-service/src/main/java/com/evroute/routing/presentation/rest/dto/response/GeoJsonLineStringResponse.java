package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Hình học tuyến đường chuẩn RFC 7946 GeoJSON LineString ([longitude, latitude])")
public record GeoJsonLineStringResponse(
        @Schema(description = "Kiểu hình học GeoJSON", example = "LineString")
        String type,
        @Schema(description = "Danh sách điểm [longitude, latitude] theo thứ tự di chuyển")
        List<List<Double>> coordinates
) {
}

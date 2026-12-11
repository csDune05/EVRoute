package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.common.model.GeoPoint;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tọa độ địa lý WGS84 (EPSG:4326).")
public record GeoPointResponse(
        @Schema(description = "Vĩ độ [-90, 90].", example = "21.028511")
        double latitude,
        @Schema(description = "Kinh độ [-180, 180].", example = "105.854165")
        double longitude
) {

    public static GeoPointResponse from(GeoPoint point) {
        if (point == null) {
            return null;
        }

        return new GeoPointResponse(point.latitude(), point.longitude());
    }
}

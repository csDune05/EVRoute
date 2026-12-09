package com.evroute.charging.presentation.rest.dto;

import com.evroute.charging.common.model.GeoPoint;

public record GeoPointResponse(
        double latitude,
        double longitude
) {

    public static GeoPointResponse from(GeoPoint point) {
        if (point == null) {
            return null;
        }
        return new GeoPointResponse(point.latitude(), point.longitude());
    }
}

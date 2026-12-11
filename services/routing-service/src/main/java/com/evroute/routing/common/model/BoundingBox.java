package com.evroute.routing.common.model;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.common.error.DomainException;

public record BoundingBox(double minLongitude, double minLatitude, double maxLongitude, double maxLatitude) {

    public BoundingBox {
        if (!Double.isFinite(minLongitude) || !Double.isFinite(maxLongitude)
                || minLongitude < GeoConstants.MIN_LONGITUDE || maxLongitude > GeoConstants.MAX_LONGITUDE
                || minLongitude >= maxLongitude) {
            throw DomainException.invalidField("bbox", "kinh độ không hợp lệ (cần -180 <= minLon < maxLon <= 180)");
        }
        if (!Double.isFinite(minLatitude) || !Double.isFinite(maxLatitude)
                || minLatitude < GeoConstants.MIN_LATITUDE || maxLatitude > GeoConstants.MAX_LATITUDE
                || minLatitude >= maxLatitude) {
            throw DomainException.invalidField("bbox", "vĩ độ không hợp lệ (cần -90 <= minLat < maxLat <= 90)");
        }
    }
}

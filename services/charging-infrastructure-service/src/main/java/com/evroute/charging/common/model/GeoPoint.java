package com.evroute.charging.common.model;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.error.DomainException;

public record GeoPoint(double latitude, double longitude) {

    public GeoPoint {
        if (!Double.isFinite(latitude)
                || latitude < GeoConstants.MIN_LATITUDE
                || latitude > GeoConstants.MAX_LATITUDE) {
            throw DomainException.invalidField("latitude", "phải nằm trong khoảng [-90, 90]");
        }
        if (!Double.isFinite(longitude)
                || longitude < GeoConstants.MIN_LONGITUDE
                || longitude > GeoConstants.MAX_LONGITUDE) {
            throw DomainException.invalidField("longitude", "phải nằm trong khoảng [-180, 180]");
        }
    }
}

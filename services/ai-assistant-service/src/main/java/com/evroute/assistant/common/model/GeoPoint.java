package com.evroute.assistant.common.model;

import com.evroute.assistant.common.error.DomainException;

public record GeoPoint(
        double latitude,
        double longitude
) {

    private static final double MIN_LAT = -90.0;
    private static final double MAX_LAT = 90.0;
    private static final double MIN_LON = -180.0;
    private static final double MAX_LON = 180.0;

    public GeoPoint {
        if (!Double.isFinite(latitude) || latitude < MIN_LAT || latitude > MAX_LAT) {
            throw DomainException.invalidField("latitude", "vĩ độ phải nằm trong khoảng [-90, 90]");
        }
        if (!Double.isFinite(longitude) || longitude < MIN_LON || longitude > MAX_LON) {
            throw DomainException.invalidField("longitude", "kinh độ phải nằm trong khoảng [-180, 180]");
        }
    }
}

package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.model.GeoPoint;

import java.util.List;
import java.util.Objects;

public record GeoLineString(List<GeoPoint> points) {

    public GeoLineString {
        Objects.requireNonNull(points, "points must not be null");
        points = List.copyOf(points);
    }
}

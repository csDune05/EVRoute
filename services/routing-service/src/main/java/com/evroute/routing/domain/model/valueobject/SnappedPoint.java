package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;

import java.util.Objects;

public record SnappedPoint(
        GeoPoint requestedLocation,
        GeoPoint snappedLocation,
        long nodeId,
        double snapDistanceMeters
) {

    public SnappedPoint {
        Objects.requireNonNull(requestedLocation, "requestedLocation must not be null");
        Objects.requireNonNull(snappedLocation, "snappedLocation must not be null");
        if (nodeId <= 0) {
            throw DomainException.invalidField("nodeId", "phải lớn hơn 0");
        }
        if (!Double.isFinite(snapDistanceMeters) || snapDistanceMeters < 0) {
            throw DomainException.invalidField("snapDistanceMeters", "phải là số không âm hợp lệ");
        }
    }
}

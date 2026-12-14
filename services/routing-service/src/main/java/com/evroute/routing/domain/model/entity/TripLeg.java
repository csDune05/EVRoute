package com.evroute.routing.domain.model.entity;

import com.evroute.routing.domain.model.valueobject.GeoLineString;

import java.util.Objects;

public record TripLeg(
        int legIndex,
        String fromLabel,
        String toLabel,
        double distanceMeters,
        double durationSeconds,
        double energyConsumedKwh,
        double departureSocPercent,
        double arrivalSocPercent,
        GeoLineString geometry
) {

    public TripLeg {
        Objects.requireNonNull(fromLabel, "fromLabel must not be null");
        Objects.requireNonNull(toLabel, "toLabel must not be null");
    }
}

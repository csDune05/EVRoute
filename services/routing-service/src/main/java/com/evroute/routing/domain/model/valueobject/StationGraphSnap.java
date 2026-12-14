package com.evroute.routing.domain.model.valueobject;

import java.time.Instant;

public record StationGraphSnap(
        Long carNodeId,
        Double carSnapDistanceMeters,
        Long motorcycleNodeId,
        Double motorcycleSnapDistanceMeters,
        Instant snappedAt
) {

    public static StationGraphSnap empty() {
        return new StationGraphSnap(null, null, null, null, null);
    }
}

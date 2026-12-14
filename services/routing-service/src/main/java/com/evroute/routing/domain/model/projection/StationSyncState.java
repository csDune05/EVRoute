package com.evroute.routing.domain.model.projection;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.model.valueobject.StationGraphSnap;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StationSyncState(
        UUID stationId,
        boolean profileSynced,
        Double latitude,
        Double longitude,
        Long carNodeId,
        Double carSnapDistanceMeters,
        Long motorcycleNodeId,
        Double motorcycleSnapDistanceMeters,
        Instant snappedAt,
        UUID lastProfileEventId,
        Instant profileOccurredAt,
        UUID lastAvailabilityEventId,
        Instant availabilityOccurredAt
) {

    private static final double COORDINATE_EPSILON = 1e-7;

    public StationSyncState {
        Objects.requireNonNull(stationId, "stationId must not be null");
    }

    public boolean hasSameCoordinates(GeoPoint point) {
        if (point == null || latitude == null || longitude == null) {
            return false;
        }

        return Math.abs(latitude - point.latitude()) <= COORDINATE_EPSILON
                && Math.abs(longitude - point.longitude()) <= COORDINATE_EPSILON;
    }

    public StationGraphSnap toExistingSnap() {
        return new StationGraphSnap(
                carNodeId,
                carSnapDistanceMeters,
                motorcycleNodeId,
                motorcycleSnapDistanceMeters,
                snappedAt
        );
    }
}

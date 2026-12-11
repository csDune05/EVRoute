package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.model.projection.availability.StationAvailability;

import java.util.Objects;

public record StationSnapshotBatchItem(
        StationDetail detail,
        StationAvailability availability,
        boolean coordinateConfidenceLow
) {

    public StationSnapshotBatchItem {
        Objects.requireNonNull(detail, "detail must not be null");
    }
}

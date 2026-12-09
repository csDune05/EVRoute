package com.evroute.charging.domain.model.projection.statistics;

import java.util.Objects;

public record StationStatisticBucket(
        String key,
        String label,
        long stationCount,
        long serviceCount
) {

    public StationStatisticBucket {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(label, "label must not be null");
    }
}

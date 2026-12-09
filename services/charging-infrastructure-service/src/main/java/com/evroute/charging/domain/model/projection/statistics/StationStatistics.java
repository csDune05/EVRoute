package com.evroute.charging.domain.model.projection.statistics;

import com.evroute.charging.domain.enums.StationStatisticDimension;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record StationStatistics(
        StationStatisticDimension groupBy,
        long stationCount,
        long serviceCount,
        List<StationStatisticBucket> buckets,
        Instant generatedAt
) {

    public StationStatistics {
        Objects.requireNonNull(groupBy, "groupBy must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        buckets = buckets == null ? List.of() : List.copyOf(buckets);
    }
}

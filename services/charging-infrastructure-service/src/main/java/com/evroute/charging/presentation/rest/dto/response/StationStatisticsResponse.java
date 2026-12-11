package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.StationStatisticDimension;

import java.time.Instant;
import java.util.List;

public record StationStatisticsResponse(
        StationStatisticDimension groupBy,
        long stationCount,
        long serviceCount,
        List<StationStatisticBucketResponse> buckets,
        Instant generatedAt
) {
}

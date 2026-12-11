package com.evroute.charging.presentation.rest.dto.response;

public record StationStatisticBucketResponse(
        String key,
        String label,
        long stationCount,
        long serviceCount
) {
}

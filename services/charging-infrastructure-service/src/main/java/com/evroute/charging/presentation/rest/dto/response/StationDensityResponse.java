package com.evroute.charging.presentation.rest.dto.response;

import java.time.Instant;
import java.util.List;

public record StationDensityResponse(
        String bbox,
        int cellSizeMeters,
        long maximumStationCount,
        List<StationDensityCellResponse> cells,
        Instant generatedAt
) {
}

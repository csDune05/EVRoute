package com.evroute.charging.presentation.rest.dto.response;

public record StationDensityCellResponse(
        String cellId,
        GeoPointResponse center,
        long stationCount
) {
}

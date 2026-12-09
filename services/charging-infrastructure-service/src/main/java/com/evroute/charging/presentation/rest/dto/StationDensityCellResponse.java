package com.evroute.charging.presentation.rest.dto;

public record StationDensityCellResponse(
        String cellId,
        GeoPointResponse center,
        long stationCount
) {
}

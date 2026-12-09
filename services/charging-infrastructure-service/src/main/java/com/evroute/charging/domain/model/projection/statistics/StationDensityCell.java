package com.evroute.charging.domain.model.projection.statistics;

import com.evroute.charging.common.model.GeoPoint;

import java.util.Objects;

public record StationDensityCell(
        String cellId,
        GeoPoint center,
        long stationCount
) {

    public StationDensityCell {
        Objects.requireNonNull(cellId, "cellId must not be null");
        Objects.requireNonNull(center, "center must not be null");
    }
}

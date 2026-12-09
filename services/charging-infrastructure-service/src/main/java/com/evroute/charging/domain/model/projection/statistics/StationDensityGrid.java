package com.evroute.charging.domain.model.projection.statistics;

import com.evroute.charging.common.model.BoundingBox;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record StationDensityGrid(
        BoundingBox boundingBox,
        int cellSizeMeters,
        long maximumStationCount,
        List<StationDensityCell> cells,
        Instant generatedAt
) {

    public StationDensityGrid {
        Objects.requireNonNull(boundingBox, "boundingBox must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        cells = cells == null ? List.of() : List.copyOf(cells);
    }
}

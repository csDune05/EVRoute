package com.evroute.charging.domain.model.projection;

import java.util.Objects;
import java.util.UUID;

public record StationImageSnapshot(
        UUID stationId,
        String imageUrl
) {

    public StationImageSnapshot {
        Objects.requireNonNull(stationId, "stationId must not be null");
    }
}

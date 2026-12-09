package com.evroute.charging.domain.model.projection;

import java.util.List;

public record StationMapPinResult(
        List<StationMapPin> items,
        long totalElements,
        boolean truncated
) {

    public StationMapPinResult {
        items = items == null ? List.of() : List.copyOf(items);
    }
}

package com.evroute.assistant.domain.model;

import com.evroute.assistant.common.model.GeoPoint;

import java.util.UUID;

public record ClientMapContext(
        GeoPoint userLocation,
        GeoPoint viewportCenter,
        String viewportBbox,
        UUID selectedStationId
) {

    public static ClientMapContext empty() {
        return new ClientMapContext(null, null, null, null);
    }
}

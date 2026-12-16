package com.evroute.assistant.domain.model;

import com.evroute.assistant.common.model.GeoPoint;

import java.util.List;
import java.util.UUID;

public record ClientMapContext(
        GeoPoint userLocation,
        GeoPoint viewportCenter,
        String viewportBbox,
        UUID selectedStationId,
        ActiveRouteContext activeRoute,
        List<RecentStationReference> recentStations
) {

    public ClientMapContext {
        recentStations = recentStations == null ? List.of() : List.copyOf(recentStations);
    }

    public ClientMapContext(
            GeoPoint userLocation,
            GeoPoint viewportCenter,
            String viewportBbox,
            UUID selectedStationId
    ) {
        this(userLocation, viewportCenter, viewportBbox, selectedStationId, null, List.of());
    }

    public ClientMapContext(
            GeoPoint userLocation,
            GeoPoint viewportCenter,
            String viewportBbox,
            UUID selectedStationId,
            ActiveRouteContext activeRoute
    ) {
        this(userLocation, viewportCenter, viewportBbox, selectedStationId, activeRoute, List.of());
    }

    public static ClientMapContext empty() {
        return new ClientMapContext(null, null, null, null, null, List.of());
    }
}

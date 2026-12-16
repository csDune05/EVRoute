package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ClientMapContextRequest(
        @Valid GeoPointRequest userLocation,
        @Valid GeoPointRequest viewportCenter,
        @Size(max = 120, message = "viewportBbox tối đa 120 ký tự")
        String viewportBbox,
        UUID selectedStationId,
        @Valid ActiveRouteContextRequest activeRoute,
        @Size(max = 10, message = "recentStations tối đa 10 trạm")
        List<@Valid RecentStationReferenceRequest> recentStations
) {

    public ClientMapContextRequest(
            GeoPointRequest userLocation,
            GeoPointRequest viewportCenter,
            String viewportBbox,
            UUID selectedStationId
    ) {
        this(userLocation, viewportCenter, viewportBbox, selectedStationId, null, null);
    }
}


package com.evroute.charging.presentation.rest.dto;

import java.util.List;

public record NearbyStationResponse(
        GeoPointResponse origin,
        int radiusMeters,
        List<NearbyStationSummaryResponse> items,
        PageMetadataResponse page
) {
}

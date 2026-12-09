package com.evroute.charging.presentation.rest.dto;

import java.util.List;

public record StationSearchResponse(
        List<StationSummaryResponse> items,
        PageMetadataResponse page
) {
}

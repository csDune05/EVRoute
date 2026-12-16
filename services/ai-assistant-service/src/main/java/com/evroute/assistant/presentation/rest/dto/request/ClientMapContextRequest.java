package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ClientMapContextRequest(
        @Valid GeoPointRequest userLocation,
        @Valid GeoPointRequest viewportCenter,
        @Size(max = 120, message = "viewportBbox tối đa 120 ký tự")
        String viewportBbox,
        UUID selectedStationId
) {
}


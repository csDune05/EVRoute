package com.evroute.charging.presentation.rest.dto;

import java.util.List;

public record StationMapPinResponse(
        List<StationMapPinItemResponse> items,
        long totalElements,
        boolean truncated
) {
}

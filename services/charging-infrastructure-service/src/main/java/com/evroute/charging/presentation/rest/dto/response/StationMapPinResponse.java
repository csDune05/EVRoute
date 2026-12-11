package com.evroute.charging.presentation.rest.dto.response;

import java.util.List;

public record StationMapPinResponse(
        List<StationMapPinItemResponse> items,
        long totalElements,
        boolean truncated
) {
}

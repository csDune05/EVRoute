package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StationAvailabilityResponse(
        UUID stationId,
        StationStatus stationStatus,
        AvailabilityState state,
        List<ServiceAvailabilityResponse> services,
        Instant generatedAt
) {
}

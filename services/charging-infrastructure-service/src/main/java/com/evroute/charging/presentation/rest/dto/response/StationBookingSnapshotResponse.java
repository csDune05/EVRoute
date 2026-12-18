package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.StationStatus;

import java.util.List;
import java.util.UUID;

public record StationBookingSnapshotResponse(
        UUID stationId,
        String name,
        String address,
        StationStatus status,
        boolean bookable,
        String timezone,
        List<BookableCapabilitySnapshotResponse> capabilities
) {
}

package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.enums.StationStatus;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationBookingSnapshot(
        UUID stationId,
        String name,
        String address,
        StationStatus status,
        boolean bookable,
        String timezone,
        List<BookableCapabilitySnapshot> capabilities
) {

    public StationBookingSnapshot {
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(address, "address must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(timezone, "timezone must not be null");
        capabilities = capabilities == null ? List.of() : List.copyOf(capabilities);
    }
}

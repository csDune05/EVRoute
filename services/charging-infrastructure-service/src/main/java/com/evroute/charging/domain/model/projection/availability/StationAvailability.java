package com.evroute.charging.domain.model.projection.availability;

import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationAvailability(
        UUID stationId,
        StationStatus stationStatus,
        AvailabilityState state,
        List<StationServiceAvailability> services,
        Instant generatedAt
) {

    public StationAvailability {
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(stationStatus, "stationStatus must not be null");
        Objects.requireNonNull(state, "state must not be null");
        Objects.requireNonNull(generatedAt, "generatedAt must not be null");
        services = services == null ? List.of() : List.copyOf(services);
    }
}

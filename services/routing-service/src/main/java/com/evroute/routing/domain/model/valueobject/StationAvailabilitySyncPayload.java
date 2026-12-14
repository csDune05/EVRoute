package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.StationStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StationAvailabilitySyncPayload(
        UUID eventId,
        Instant occurredAt,
        UUID stationId,
        StationStatus stationStatus,
        AvailabilityState overallState,
        Integer totalOperationalPorts,
        Integer totalAvailablePorts,
        Integer totalOperationalSwapSlots,
        Integer totalReadyBatteries,
        Instant latestObservedAt,
        String availabilityServicesJson
) {

    public StationAvailabilitySyncPayload {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(stationStatus, "stationStatus must not be null");
        Objects.requireNonNull(overallState, "overallState must not be null");
        availabilityServicesJson = (availabilityServicesJson == null || availabilityServicesJson.isBlank())
                ? "[]"
                : availabilityServicesJson;
    }
}

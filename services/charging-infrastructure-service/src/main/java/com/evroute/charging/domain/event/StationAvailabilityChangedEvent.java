package com.evroute.charging.domain.event;

import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationAvailabilityChangedEvent(
        UUID eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        UUID stationId,
        StationAvailabilityEventSourceAction sourceAction,
        StationStatus stationStatus,
        AvailabilityState overallState,
        Integer totalOperationalPorts,
        Integer totalAvailablePorts,
        Integer totalOperationalSwapSlots,
        Integer totalReadyBatteries,
        Instant latestObservedAt,
        List<StationServiceAvailability> services
) {

    public static final String EVENT_TYPE = "STATION_AVAILABILITY_CHANGED";
    public static final int SCHEMA_VERSION = 1;

    public StationAvailabilityChangedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(eventType, "eventType must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(sourceAction, "sourceAction must not be null");
        Objects.requireNonNull(stationStatus, "stationStatus must not be null");
        Objects.requireNonNull(overallState, "overallState must not be null");
        services = services == null ? List.of() : List.copyOf(services);
    }
}

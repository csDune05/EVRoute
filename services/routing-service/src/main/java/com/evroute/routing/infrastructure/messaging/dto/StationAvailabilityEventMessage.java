package com.evroute.routing.infrastructure.messaging.dto;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public record StationAvailabilityEventMessage(
        UUID eventId,
        String eventType,
        Integer schemaVersion,
        Instant occurredAt,
        UUID stationId,
        String sourceAction,
        String stationStatus,
        String overallState,
        Integer totalOperationalPorts,
        Integer totalAvailablePorts,
        Integer totalOperationalSwapSlots,
        Integer totalReadyBatteries,
        Instant latestObservedAt,
        JsonNode services
) {
}

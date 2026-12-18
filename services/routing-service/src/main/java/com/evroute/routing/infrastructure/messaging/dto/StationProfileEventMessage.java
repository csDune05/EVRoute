package com.evroute.routing.infrastructure.messaging.dto;

import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StationProfileEventMessage(
        UUID eventId,
        String eventType,
        Integer schemaVersion,
        Instant occurredAt,
        UUID stationId,
        String sourceAction,
        String name,
        String address,
        String status,
        Boolean bookable,
        String timezone,
        GeoPointMessage location,
        Boolean coordinateConfidenceLow,
        AdministrativeAreaMessage administrativeArea,
        List<String> serviceTypes,
        List<String> connectorTypeCodes,
        List<String> currentTypes,
        BigDecimal maximumPowerKw,
        Boolean openingHoursKnown,
        JsonNode openingPeriods,
        JsonNode services,
        Instant stationUpdatedAt
) {

    public record GeoPointMessage(Double latitude, Double longitude) {
    }

    public record AdministrativeAreaMessage(Integer id, String name) {
    }
}

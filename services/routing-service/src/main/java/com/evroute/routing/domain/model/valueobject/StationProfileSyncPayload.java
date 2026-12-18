package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationProfileSyncPayload(
        UUID eventId,
        Instant occurredAt,
        UUID stationId,
        String name,
        String address,
        StationStatus status,
        boolean bookable,
        String timezone,
        GeoPoint location,
        boolean coordinateConfidenceLow,
        Integer administrativeAreaId,
        String administrativeAreaName,
        List<String> serviceTypes,
        List<String> connectorTypeCodes,
        List<String> currentTypes,
        BigDecimal maximumPowerKw,
        boolean openingHoursKnown,
        String openingPeriodsJson,
        String servicesJson,
        Instant stationUpdatedAt
) {

    public StationProfileSyncPayload {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(stationUpdatedAt, "stationUpdatedAt must not be null");
        timezone = (timezone == null || timezone.isBlank()) ? GeoConstants.DEFAULT_TIMEZONE : timezone.trim();
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
        connectorTypeCodes = connectorTypeCodes == null ? List.of() : List.copyOf(connectorTypeCodes);
        currentTypes = currentTypes == null ? List.of() : List.copyOf(currentTypes);
        openingPeriodsJson = (openingPeriodsJson == null || openingPeriodsJson.isBlank()) ? "[]" : openingPeriodsJson;
        servicesJson = (servicesJson == null || servicesJson.isBlank()) ? "[]" : servicesJson;
    }
}

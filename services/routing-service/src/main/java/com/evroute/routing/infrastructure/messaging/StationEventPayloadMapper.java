package com.evroute.routing.infrastructure.messaging;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import com.evroute.routing.infrastructure.messaging.dto.StationAvailabilityEventMessage;
import com.evroute.routing.infrastructure.messaging.dto.StationProfileEventMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Component
@RequiredArgsConstructor
public class StationEventPayloadMapper {

    private static final String EMPTY_JSON_ARRAY = "[]";

    private final ObjectMapper objectMapper;

    public StationProfileSyncPayload parseProfileEvent(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            throw DomainException.invalidField("payload", "nội dung bản tin hồ sơ trạm không được rỗng");
        }

        StationProfileEventMessage message = objectMapper.readValue(rawJson, StationProfileEventMessage.class);
        requireProfileFields(message);

        GeoPoint location = toGeoPoint(message.location());
        Integer areaId = message.administrativeArea() != null ? message.administrativeArea().id() : null;
        String areaName = message.administrativeArea() != null ? message.administrativeArea().name() : null;

        return new StationProfileSyncPayload(
                message.eventId(),
                message.occurredAt(),
                message.stationId(),
                message.name(),
                message.address(),
                StationStatus.fromCode(message.status()),
                Boolean.TRUE.equals(message.bookable()),
                message.timezone(),
                location,
                Boolean.TRUE.equals(message.coordinateConfidenceLow()),
                areaId,
                areaName,
                normalizeStringList(message.serviceTypes()),
                normalizeStringList(message.connectorTypeCodes()),
                normalizeStringList(message.currentTypes()),
                message.maximumPowerKw(),
                Boolean.TRUE.equals(message.openingHoursKnown()),
                toJsonArrayString(message.openingPeriods()),
                toJsonArrayString(message.services()),
                message.stationUpdatedAt() != null ? message.stationUpdatedAt() : message.occurredAt()
        );
    }

    public StationAvailabilitySyncPayload parseAvailabilityEvent(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            throw DomainException.invalidField("payload", "nội dung bản tin khả dụng trạm không được rỗng");
        }

        StationAvailabilityEventMessage message = objectMapper.readValue(
                rawJson,
                StationAvailabilityEventMessage.class
        );
        requireAvailabilityFields(message);

        return new StationAvailabilitySyncPayload(
                message.eventId(),
                message.occurredAt(),
                message.stationId(),
                StationStatus.fromCode(message.stationStatus()),
                AvailabilityState.fromCode(message.overallState()),
                message.totalOperationalPorts(),
                message.totalAvailablePorts(),
                message.totalOperationalSwapSlots(),
                message.totalReadyBatteries(),
                message.latestObservedAt(),
                toJsonArrayString(message.services())
        );
    }

    private static void requireProfileFields(StationProfileEventMessage message) {
        if (message == null || message.eventId() == null || message.occurredAt() == null
                || message.stationId() == null) {
            throw DomainException.invalidField("event", "thiếu eventId, occurredAt hoặc stationId trong hồ sơ trạm");
        }
    }

    private static void requireAvailabilityFields(StationAvailabilityEventMessage message) {
        if (message == null || message.eventId() == null || message.occurredAt() == null
                || message.stationId() == null) {
            throw DomainException.invalidField(
                    "event",
                    "thiếu eventId, occurredAt hoặc stationId trong sự kiện khả dụng trạm"
            );
        }
    }

    private static GeoPoint toGeoPoint(StationProfileEventMessage.GeoPointMessage location) {
        if (location == null || location.latitude() == null || location.longitude() == null) {
            return null;
        }

        return new GeoPoint(location.latitude(), location.longitude());
    }

    private static List<String> normalizeStringList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private String toJsonArrayString(JsonNode node) {
        if (node == null || node.isNull() || !node.isArray()) {
            return EMPTY_JSON_ARRAY;
        }

        return objectMapper.writeValueAsString(node);
    }
}

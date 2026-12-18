package com.evroute.routing.infrastructure.messaging;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StationEventPayloadMapperTest {

    private final StationEventPayloadMapper mapper = new StationEventPayloadMapper(new ObjectMapper());

    @Test
    void parseProfileEvent_shouldMapProducerPayloadAndIgnoreUnknownFields() {
        UUID eventId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        String json = """
                {
                  "eventId": "%s",
                  "eventType": "STATION_PROFILE_CHANGED",
                  "schemaVersion": 1,
                  "occurredAt": "2026-12-14T03:00:00Z",
                  "stationId": "%s",
                  "sourceAction": "STATION_CREATED",
                  "name": "Trạm sạc VinFast Tràng Tiền",
                  "address": "24 Hai Bà Trưng, Hoàn Kiếm, Hà Nội",
                  "status": "ACTIVE",
                  "bookable": true,
                  "timezone": "Asia/Ho_Chi_Minh",
                  "location": { "latitude": 21.0245, "longitude": 105.8532 },
                  "coordinateConfidenceLow": false,
                  "administrativeArea": {
                    "id": 1,
                    "code": "HN-HK",
                    "name": "Hoàn Kiếm",
                    "cityName": "Hà Nội",
                    "areaType": "DISTRICT"
                  },
                  "serviceTypes": ["CAR_CHARGING", "CAR_CHARGING"],
                  "connectorTypeCodes": ["CCS2", "TYPE2"],
                  "currentTypes": ["DC", "AC"],
                  "maximumPowerKw": 150.00,
                  "openingHoursKnown": true,
                  "openingPeriods": [{"dayOfWeek":"MON","periodNumber":1,"type":"OPEN_24H"}],
                  "services": [{"serviceId":"%s","serviceType":"CAR_CHARGING"}],
                  "stationUpdatedAt": "2026-12-14T02:59:59Z",
                  "futureExtraField": "ignored-safely"
                }
                """.formatted(eventId, stationId, UUID.randomUUID());

        StationProfileSyncPayload payload = mapper.parseProfileEvent(json);

        assertThat(payload.eventId()).isEqualTo(eventId);
        assertThat(payload.stationId()).isEqualTo(stationId);
        assertThat(payload.status()).isEqualTo(StationStatus.ACTIVE);
        assertThat(payload.bookable()).isTrue();
        assertThat(payload.location().latitude()).isEqualTo(21.0245);
        assertThat(payload.administrativeAreaId()).isEqualTo(1);
        assertThat(payload.administrativeAreaName()).isEqualTo("Hoàn Kiếm");
        assertThat(payload.serviceTypes()).containsExactly("CAR_CHARGING");
        assertThat(payload.connectorTypeCodes()).containsExactly("CCS2", "TYPE2");
        assertThat(payload.maximumPowerKw()).isEqualByComparingTo(new BigDecimal("150.00"));
        assertThat(payload.openingPeriodsJson()).contains("OPEN_24H");
        assertThat(payload.servicesJson()).contains("CAR_CHARGING");
    }

    @Test
    void parseAvailabilityEvent_shouldPreserveNullUnknownCounts() {
        UUID eventId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        String json = """
                {
                  "eventId": "%s",
                  "eventType": "STATION_AVAILABILITY_CHANGED",
                  "schemaVersion": 1,
                  "occurredAt": "2026-12-14T03:05:00Z",
                  "stationId": "%s",
                  "sourceAction": "AVAILABILITY_UPDATED",
                  "stationStatus": "ACTIVE",
                  "overallState": "UNKNOWN",
                  "totalOperationalPorts": 6,
                  "totalAvailablePorts": null,
                  "totalOperationalSwapSlots": null,
                  "totalReadyBatteries": null,
                  "latestObservedAt": null,
                  "services": []
                }
                """.formatted(eventId, stationId);

        StationAvailabilitySyncPayload payload = mapper.parseAvailabilityEvent(json);

        assertThat(payload.eventId()).isEqualTo(eventId);
        assertThat(payload.overallState()).isEqualTo(AvailabilityState.UNKNOWN);
        assertThat(payload.totalOperationalPorts()).isEqualTo(6);
        assertThat(payload.totalAvailablePorts()).isNull();
        assertThat(payload.latestObservedAt()).isNull();
    }

    @Test
    void parseProfileEvent_shouldDefaultBookableToFalseWhenOmittedInLegacyPayload() {
        UUID eventId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        String legacyJson = """
                {
                  "eventId": "%s",
                  "occurredAt": "2026-12-14T03:00:00Z",
                  "stationId": "%s",
                  "name": "Trạm Legacy",
                  "address": "Hà Nội",
                  "status": "ACTIVE",
                  "timezone": "Asia/Ho_Chi_Minh"
                }
                """.formatted(eventId, stationId);

        StationProfileSyncPayload payload = mapper.parseProfileEvent(legacyJson);

        assertThat(payload.bookable()).isFalse();
    }

    @Test
    void parseProfileEvent_shouldRejectMissingRequiredIds() {
        assertThatThrownBy(() -> mapper.parseProfileEvent("{\"status\":\"ACTIVE\"}"))
                .isInstanceOf(DomainException.class);
    }
}

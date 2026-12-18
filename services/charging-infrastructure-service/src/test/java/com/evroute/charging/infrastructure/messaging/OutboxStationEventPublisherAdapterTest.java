package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent.OpeningPeriodSnapshot;
import com.evroute.charging.infrastructure.config.ChargingProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxStationEventPublisherAdapterTest {

    private static final Instant NOW = Instant.parse("2026-12-11T09:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final UUID STATION_ID = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");

    @Mock
    private OutboxEventStore outboxEventStore;

    @Captor
    private ArgumentCaptor<List<OutboxEventRecord>> recordsCaptor;

    private OutboxStationEventPublisherAdapter adapter;

    @BeforeEach
    void setUp() {
        ChargingProperties properties = new ChargingProperties(
                Duration.ofMinutes(15),
                20, 100, 2000, 5000, 100, 100000, 1000, 250, 10000,
                null,
                null,
                null,
                null
        );
        adapter = new OutboxStationEventPublisherAdapter(
                outboxEventStore,
                new ObjectMapper(),
                properties,
                FIXED_CLOCK
        );
    }

    @Test
    void publishStationProfileChanged_shouldSerializeJsonAndInsertPendingOutboxRecord() {
        UUID eventId = UUID.randomUUID();
        StationProfileChangedEvent event = new StationProfileChangedEvent(
                eventId,
                StationProfileChangedEvent.EVENT_TYPE,
                StationProfileChangedEvent.SCHEMA_VERSION,
                NOW,
                STATION_ID,
                StationProfileEventSourceAction.CREATED,
                "Vincom Mỹ Đình",
                "Số 1 Lê Đức Thọ, Hà Nội",
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                new GeoPoint(21.028915, 105.768112),
                false,
                null,
                List.of(StationServiceType.CAR_CHARGING),
                List.of("CCS2"),
                List.of(ChargingCurrentType.DC),
                new BigDecimal("60"),
                true,
                List.of(new OpeningPeriodSnapshot(
                        DayOfWeekCode.MONDAY,
                        1,
                        OpeningPeriodType.TIME_RANGE,
                        LocalTime.of(8, 0),
                        LocalTime.of(22, 0)
                )),
                List.of(),
                NOW
        );

        adapter.publishStationProfileChanged(event);

        verify(outboxEventStore).insertBatch(recordsCaptor.capture());
        List<OutboxEventRecord> saved = recordsCaptor.getValue();
        assertThat(saved).hasSize(1);

        OutboxEventRecord record = saved.getFirst();
        assertThat(record.id()).isEqualTo(eventId);
        assertThat(record.aggregateType()).isEqualTo("STATION");
        assertThat(record.aggregateId()).isEqualTo(STATION_ID);
        assertThat(record.topic()).isEqualTo("evroute.charging.station-profile.v1");
        assertThat(record.eventKey()).isEqualTo(STATION_ID.toString());
        assertThat(record.eventType()).isEqualTo("STATION_PROFILE_CHANGED");
        assertThat(record.schemaVersion()).isEqualTo(1);
        assertThat(record.status()).isEqualTo(OutboxEventStatus.PENDING);
        assertThat(record.payload())
                .contains("\"eventType\":\"STATION_PROFILE_CHANGED\"")
                .contains("\"bookable\":true")
                .contains("\"occurredAt\":\"2026-12-11T09:00:00Z\"")
                .contains("\"opensAt\":\"08:00:00\"")
                .contains("\"closesAt\":\"22:00:00\"");
    }

    @Test
    void publishStationAvailabilityChangedBatch_shouldPreserveNullCountsAndUseAvailabilityTopic() {
        UUID eventId = UUID.randomUUID();
        StationAvailabilityChangedEvent event = new StationAvailabilityChangedEvent(
                eventId,
                StationAvailabilityChangedEvent.EVENT_TYPE,
                StationAvailabilityChangedEvent.SCHEMA_VERSION,
                NOW,
                STATION_ID,
                StationAvailabilityEventSourceAction.AVAILABILITY_UPDATED,
                StationStatus.ACTIVE,
                AvailabilityState.UNKNOWN,
                4,
                null,
                null,
                null,
                null,
                List.of()
        );

        adapter.publishStationAvailabilityChangedBatch(List.of(event));

        verify(outboxEventStore).insertBatch(recordsCaptor.capture());
        OutboxEventRecord record = recordsCaptor.getValue().getFirst();
        assertThat(record.topic()).isEqualTo("evroute.charging.station-availability.v1");
        assertThat(record.eventKey()).isEqualTo(STATION_ID.toString());
        assertThat(record.payload())
                .contains("\"totalOperationalPorts\":4")
                .contains("\"totalAvailablePorts\":null");
    }
}

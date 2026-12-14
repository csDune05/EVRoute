package com.evroute.routing.infrastructure.messaging;

import com.evroute.routing.application.usecase.SyncStationAvailabilityUseCase;
import com.evroute.routing.application.usecase.SyncStationProfileUseCase;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationEventsKafkaConsumerTest {

    @Mock
    private SyncStationProfileUseCase syncStationProfileUseCase;

    @Mock
    private SyncStationAvailabilityUseCase syncStationAvailabilityUseCase;

    @Mock
    private Acknowledgment acknowledgment;

    private StationEventsKafkaConsumer consumer;

    @BeforeEach
    void setUp() {
        StationEventPayloadMapper mapper = new StationEventPayloadMapper(new ObjectMapper());
        consumer = new StationEventsKafkaConsumer(
                mapper,
                syncStationProfileUseCase,
                syncStationAvailabilityUseCase
        );
    }

    @Test
    void onStationProfileChanged_shouldInvokeUseCaseAndAcknowledge() {
        UUID eventId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        String json = """
                {
                  "eventId": "%s",
                  "occurredAt": "2026-12-14T03:00:00Z",
                  "stationId": "%s",
                  "name": "Trạm test",
                  "address": "Hà Nội",
                  "status": "ACTIVE",
                  "stationUpdatedAt": "2026-12-14T03:00:00Z"
                }
                """.formatted(eventId, stationId);
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "evroute.charging.station-profile.v1", 0, 1L, stationId.toString(), json
        );
        when(syncStationProfileUseCase.execute(any(StationProfileSyncPayload.class)))
                .thenReturn(StationSyncOutcome.APPLIED);

        consumer.onStationProfileChanged(record, acknowledgment);

        verify(syncStationProfileUseCase).execute(any(StationProfileSyncPayload.class));
        verify(acknowledgment).acknowledge();
    }

    @Test
    void onStationProfileChanged_shouldSkipAndAcknowledgePoisonPillJson() {
        ConsumerRecord<String, String> corruptRecord = new ConsumerRecord<>(
                "evroute.charging.station-profile.v1", 0, 2L, "bad-key", "{invalid-json"
        );

        consumer.onStationProfileChanged(corruptRecord, acknowledgment);

        verifyNoInteractions(syncStationProfileUseCase);
        verify(acknowledgment).acknowledge();
    }

    @Test
    void onStationAvailabilityChanged_shouldNotAcknowledge_whenTransientFailureOccurs() {
        UUID eventId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        String json = """
                {
                  "eventId": "%s",
                  "occurredAt": "2026-12-14T03:05:00Z",
                  "stationId": "%s",
                  "stationStatus": "ACTIVE",
                  "overallState": "AVAILABLE",
                  "totalOperationalPorts": 4,
                  "totalAvailablePorts": 2
                }
                """.formatted(eventId, stationId);
        ConsumerRecord<String, String> record = new ConsumerRecord<>(
                "evroute.charging.station-availability.v1", 0, 10L, stationId.toString(), json
        );
        when(syncStationAvailabilityUseCase.execute(any(StationAvailabilitySyncPayload.class)))
                .thenThrow(new IllegalStateException("Temporary DB timeout"));

        assertThatThrownBy(() -> consumer.onStationAvailabilityChanged(record, acknowledgment))
                .isInstanceOf(IllegalStateException.class);
        verify(acknowledgment, never()).acknowledge();
    }
}

package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.infrastructure.config.ChargingProperties;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxKafkaRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-11T09:30:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private OutboxEventStore outboxEventStore;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Captor
    private ArgumentCaptor<ProducerRecord<String, String>> producerRecordCaptor;

    private OutboxKafkaRelay relay;

    @BeforeEach
    void setUp() {
        ChargingProperties properties = new ChargingProperties(
                Duration.ofMinutes(15),
                20, 100, 2000, 5000, 100, 100000, 1000, 250, 10000,
                null,
                null,
                new ChargingProperties.OutboxProperties(true, 1000L, 50, 3, 2000L, 5000L),
                null
        );
        relay = new OutboxKafkaRelay(outboxEventStore, kafkaTemplate, properties, FIXED_CLOCK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void relayBatchOnce_shouldSendWithStationKeyAndHeadersThenMarkSent() {
        OutboxEventRecord event = sampleEvent(0);
        SendResult<String, String> sendResult = mock(SendResult.class);
        when(outboxEventStore.findPendingDue(NOW, 50)).thenReturn(List.of(event));
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));

        int sent = relay.relayBatchOnce();

        assertThat(sent).isEqualTo(1);
        verify(kafkaTemplate).send(producerRecordCaptor.capture());

        ProducerRecord<String, String> record = producerRecordCaptor.getValue();
        assertThat(record.topic()).isEqualTo("evroute.charging.station-profile.v1");
        assertThat(record.key()).isEqualTo(event.eventKey());
        assertThat(record.value()).isEqualTo(event.payload());
        assertThat(new String(record.headers().lastHeader("eventId").value(), StandardCharsets.UTF_8))
                .isEqualTo(event.id().toString());
        assertThat(new String(record.headers().lastHeader("eventType").value(), StandardCharsets.UTF_8))
                .isEqualTo("STATION_PROFILE_CHANGED");
        assertThat(new String(record.headers().lastHeader("schemaVersion").value(), StandardCharsets.UTF_8))
                .isEqualTo("1");

        verify(outboxEventStore).markSent(event.id(), NOW);
    }

    @Test
    @SuppressWarnings("unchecked")
    void relayBatchOnce_shouldScheduleBackoffRetryWhenKafkaSendFails() {
        OutboxEventRecord event = sampleEvent(1);
        CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Broker unavailable"));
        when(outboxEventStore.findPendingDue(NOW, 50)).thenReturn(List.of(event));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(failedFuture);

        int sent = relay.relayBatchOnce();

        assertThat(sent).isZero();
        verify(outboxEventStore).recordFailure(
                eq(event.id()),
                eq(OutboxEventStatus.PENDING),
                eq(2),
                eq(NOW.plusMillis(4000L)),
                any(String.class)
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void relayBatchOnce_shouldMarkFailedWhenMaxRetriesReached() {
        OutboxEventRecord event = sampleEvent(2);
        CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Serialization rejected"));
        when(outboxEventStore.findPendingDue(NOW, 50)).thenReturn(List.of(event));
        when(kafkaTemplate.send(any(ProducerRecord.class))).thenReturn(failedFuture);

        int sent = relay.relayBatchOnce();

        assertThat(sent).isZero();
        verify(outboxEventStore).recordFailure(
                eq(event.id()),
                eq(OutboxEventStatus.FAILED),
                eq(3),
                eq(NOW),
                any(String.class)
        );
    }

    private static OutboxEventRecord sampleEvent(int retryCount) {
        UUID eventId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID stationId = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");

        return new OutboxEventRecord(
                eventId,
                "STATION",
                stationId,
                "evroute.charging.station-profile.v1",
                stationId.toString(),
                "STATION_PROFILE_CHANGED",
                1,
                "{\"eventType\":\"STATION_PROFILE_CHANGED\"}",
                OutboxEventStatus.PENDING,
                retryCount,
                NOW,
                null,
                NOW,
                NOW,
                null
        );
    }
}

package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.infrastructure.config.ChargingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxStationEventPublisherAdapter implements StationEventPublisherPort {

    private static final String STATION_AGGREGATE_TYPE = "STATION";

    private final OutboxEventStore outboxEventStore;
    private final ObjectMapper objectMapper;
    private final ChargingProperties properties;
    private final Clock clock;

    @Override
    public void publishStationProfileChanged(StationProfileChangedEvent event) {
        publishStationProfileChangedBatch(List.of(event));
    }

    @Override
    public void publishStationAvailabilityChanged(StationAvailabilityChangedEvent event) {
        publishStationAvailabilityChangedBatch(List.of(event));
    }

    @Override
    public void publishStationProfileChangedBatch(List<StationProfileChangedEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        Instant createdAt = Instant.now(clock);
        String topic = properties.kafka().stationProfileTopic();
        List<OutboxEventRecord> records = events.stream()
                .map(event -> toProfileOutboxRecord(event, topic, createdAt))
                .toList();

        outboxEventStore.insertBatch(records);
        log.debug("Enqueued {} {} outbox event(s) for topic {}",
                records.size(), StationProfileChangedEvent.EVENT_TYPE, topic);
    }

    @Override
    public void publishStationAvailabilityChangedBatch(List<StationAvailabilityChangedEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        Instant createdAt = Instant.now(clock);
        String topic = properties.kafka().stationAvailabilityTopic();
        List<OutboxEventRecord> records = events.stream()
                .map(event -> toAvailabilityOutboxRecord(event, topic, createdAt))
                .toList();

        outboxEventStore.insertBatch(records);
        log.debug("Enqueued {} {} outbox event(s) for topic {}",
                records.size(), StationAvailabilityChangedEvent.EVENT_TYPE, topic);
    }

    private OutboxEventRecord toProfileOutboxRecord(
            StationProfileChangedEvent event,
            String topic,
            Instant createdAt
    ) {
        String payload = objectMapper.writeValueAsString(event);

        return new OutboxEventRecord(
                event.eventId(),
                STATION_AGGREGATE_TYPE,
                event.stationId(),
                topic,
                event.stationId().toString(),
                event.eventType(),
                event.schemaVersion(),
                payload,
                OutboxEventStatus.PENDING,
                0,
                createdAt,
                null,
                event.occurredAt(),
                createdAt,
                null
        );
    }

    private OutboxEventRecord toAvailabilityOutboxRecord(
            StationAvailabilityChangedEvent event,
            String topic,
            Instant createdAt
    ) {
        String payload = objectMapper.writeValueAsString(event);

        return new OutboxEventRecord(
                event.eventId(),
                STATION_AGGREGATE_TYPE,
                event.stationId(),
                topic,
                event.stationId().toString(),
                event.eventType(),
                event.schemaVersion(),
                payload,
                OutboxEventStatus.PENDING,
                0,
                createdAt,
                null,
                event.occurredAt(),
                createdAt,
                null
        );
    }
}

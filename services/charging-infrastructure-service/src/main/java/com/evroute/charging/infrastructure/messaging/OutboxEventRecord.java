package com.evroute.charging.infrastructure.messaging;

import java.time.Instant;
import java.util.UUID;

public record OutboxEventRecord(
        UUID id,
        String aggregateType,
        UUID aggregateId,
        String topic,
        String eventKey,
        String eventType,
        int schemaVersion,
        String payload,
        OutboxEventStatus status,
        int retryCount,
        Instant nextAttemptAt,
        String lastError,
        Instant occurredAt,
        Instant createdAt,
        Instant sentAt
) {
}

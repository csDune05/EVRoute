package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.infrastructure.config.ChargingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxKafkaRelay {

    private static final String HEADER_EVENT_ID = "eventId";
    private static final String HEADER_EVENT_TYPE = "eventType";
    private static final String HEADER_SCHEMA_VERSION = "schemaVersion";
    private static final int MAX_BACKOFF_SHIFT = 10;
    private static final long MAX_BACKOFF_MS = 300_000L;
    private static final int MAX_ERROR_LENGTH = 1000;

    private final OutboxEventStore outboxEventStore;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ChargingProperties properties;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${evroute.charging.outbox.poll-interval-ms:1000}")
    public void pollAndRelay() {
        if (!properties.outbox().relayEnabled()) {
            return;
        }

        relayBatchOnce();
    }

    public int relayBatchOnce() {
        Instant now = Instant.now(clock);
        int batchSize = properties.outbox().batchSize();
        List<OutboxEventRecord> pendingEvents = outboxEventStore.findPendingDue(now, batchSize);
        if (pendingEvents.isEmpty()) {
            return 0;
        }

        int sentCount = 0;
        for (OutboxEventRecord event : pendingEvents) {
            if (publishSingleEvent(event)) {
                sentCount++;
            }
        }

        if (sentCount > 0) {
            log.info("Outbox relay published {}/{} pending event(s) to Kafka", sentCount, pendingEvents.size());
        }

        return sentCount;
    }

    private boolean publishSingleEvent(OutboxEventRecord event) {
        ChargingProperties.OutboxProperties outboxProps = properties.outbox();
        ProducerRecord<String, String> record = buildProducerRecord(event);

        try {
            kafkaTemplate.send(record).get(outboxProps.sendTimeoutMs(), TimeUnit.MILLISECONDS);
            outboxEventStore.markSent(event.id(), Instant.now(clock));

            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            handlePublishFailure(event, ex, outboxProps);

            return false;
        } catch (Exception ex) {
            handlePublishFailure(event, ex, outboxProps);

            return false;
        }
    }

    private void handlePublishFailure(
            OutboxEventRecord event,
            Exception ex,
            ChargingProperties.OutboxProperties outboxProps
    ) {
        int nextRetryCount = event.retryCount() + 1;
        Instant now = Instant.now(clock);
        String errorSummary = summarizeError(ex);

        if (nextRetryCount >= outboxProps.maxRetries()) {
            outboxEventStore.recordFailure(
                    event.id(),
                    OutboxEventStatus.FAILED,
                    nextRetryCount,
                    now,
                    errorSummary
            );
            log.error(
                    "Outbox event permanently failed after {} attempts [eventId={}, topic={}, key={}]: {}",
                    nextRetryCount,
                    event.id(),
                    event.topic(),
                    event.eventKey(),
                    errorSummary
            );

            return;
        }

        long backoffMs = computeBackoffMs(outboxProps.initialBackoffMs(), event.retryCount());
        Instant nextAttemptAt = now.plusMillis(backoffMs);
        outboxEventStore.recordFailure(
                event.id(),
                OutboxEventStatus.PENDING,
                nextRetryCount,
                nextAttemptAt,
                errorSummary
        );
        log.warn(
                "Outbox publish failed; scheduled retry {}/{} in {} ms [eventId={}, topic={}, key={}]: {}",
                nextRetryCount,
                outboxProps.maxRetries(),
                backoffMs,
                event.id(),
                event.topic(),
                event.eventKey(),
                errorSummary
        );
    }

    private static ProducerRecord<String, String> buildProducerRecord(OutboxEventRecord event) {
        ProducerRecord<String, String> record = new ProducerRecord<>(
                event.topic(),
                event.eventKey(),
                event.payload()
        );
        record.headers().add(new RecordHeader(HEADER_EVENT_ID, utf8(event.id().toString())));
        record.headers().add(new RecordHeader(HEADER_EVENT_TYPE, utf8(event.eventType())));
        record.headers().add(new RecordHeader(HEADER_SCHEMA_VERSION, utf8(String.valueOf(event.schemaVersion()))));

        return record;
    }

    private static long computeBackoffMs(long initialBackoffMs, int currentRetryCount) {
        int shift = Math.min(Math.max(currentRetryCount, 0), MAX_BACKOFF_SHIFT);
        long computed = initialBackoffMs * (1L << shift);

        return Math.min(computed, MAX_BACKOFF_MS);
    }

    private static String summarizeError(Exception ex) {
        String raw = ex.getClass().getSimpleName() + ": " + (ex.getMessage() != null ? ex.getMessage() : "unknown");

        return raw.length() <= MAX_ERROR_LENGTH ? raw : raw.substring(0, MAX_ERROR_LENGTH);
    }

    private static byte[] utf8(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }
}

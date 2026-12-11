package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.infrastructure.persistence.query.StationQueryRows;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OutboxEventStore {

    private static final String INSERT_SQL = """
            INSERT INTO public.outbox_events (
                id,
                aggregate_type,
                aggregate_id,
                topic,
                event_key,
                event_type,
                schema_version,
                payload,
                status,
                retry_count,
                next_attempt_at,
                last_error,
                occurred_at,
                created_at,
                sent_at
            ) VALUES (
                :id,
                :aggregateType,
                :aggregateId,
                :topic,
                :eventKey,
                :eventType,
                :schemaVersion,
                CAST(:payload AS jsonb),
                :status,
                :retryCount,
                :nextAttemptAt,
                :lastError,
                :occurredAt,
                :createdAt,
                :sentAt
            )
            """;

    private static final String FIND_PENDING_DUE_SQL = """
            SELECT
                id,
                aggregate_type,
                aggregate_id,
                topic,
                event_key,
                event_type,
                schema_version,
                payload::text AS payload,
                status,
                retry_count,
                next_attempt_at,
                last_error,
                occurred_at,
                created_at,
                sent_at
            FROM public.outbox_events
            WHERE status = 'PENDING'
              AND next_attempt_at <= :now
            ORDER BY created_at ASC, id ASC
            LIMIT :limit
            """;

    private static final String MARK_SENT_SQL = """
            UPDATE public.outbox_events
            SET status = 'SENT',
                sent_at = :sentAt,
                last_error = NULL
            WHERE id = :id
            """;

    private static final String RECORD_FAILURE_SQL = """
            UPDATE public.outbox_events
            SET status = :status,
                retry_count = :retryCount,
                next_attempt_at = :nextAttemptAt,
                last_error = :lastError
            WHERE id = :id
            """;

    private static final String COUNT_BY_AGGREGATE_SQL = """
            SELECT COUNT(*)
            FROM public.outbox_events
            WHERE aggregate_id = :aggregateId
              AND status = :status
            """;

    private static final RowMapper<OutboxEventRecord> ROW_MAPPER = (rs, rowNum) -> new OutboxEventRecord(
            StationQueryRows.readUuid(rs, "id"),
            rs.getString("aggregate_type"),
            StationQueryRows.readUuid(rs, "aggregate_id"),
            rs.getString("topic"),
            rs.getString("event_key"),
            rs.getString("event_type"),
            rs.getInt("schema_version"),
            rs.getString("payload"),
            OutboxEventStatus.valueOf(rs.getString("status")),
            rs.getInt("retry_count"),
            StationQueryRows.readInstant(rs, "next_attempt_at"),
            rs.getString("last_error"),
            StationQueryRows.readInstant(rs, "occurred_at"),
            StationQueryRows.readInstant(rs, "created_at"),
            StationQueryRows.readInstant(rs, "sent_at")
    );

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public void insert(OutboxEventRecord event) {
        insertBatch(List.of(event));
    }

    public void insertBatch(List<OutboxEventRecord> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        SqlParameterSource[] batchParams = events.stream()
                .map(OutboxEventStore::toInsertParams)
                .toArray(SqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(INSERT_SQL, batchParams);
    }

    public List<OutboxEventRecord> findPendingDue(Instant now, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("now", toUtcOffsetDateTime(now))
                .addValue("limit", limit);

        return jdbcTemplate.query(FIND_PENDING_DUE_SQL, params, ROW_MAPPER);
    }

    public void markSent(UUID id, Instant sentAt) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("sentAt", toUtcOffsetDateTime(sentAt));

        jdbcTemplate.update(MARK_SENT_SQL, params);
    }

    public void recordFailure(
            UUID id,
            OutboxEventStatus status,
            int retryCount,
            Instant nextAttemptAt,
            String lastError
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("status", status.name())
                .addValue("retryCount", retryCount)
                .addValue("nextAttemptAt", toUtcOffsetDateTime(nextAttemptAt))
                .addValue("lastError", lastError);

        jdbcTemplate.update(RECORD_FAILURE_SQL, params);
    }

    public long countByAggregateAndStatus(UUID aggregateId, OutboxEventStatus status) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("aggregateId", aggregateId)
                .addValue("status", status.name());

        Long count = jdbcTemplate.queryForObject(COUNT_BY_AGGREGATE_SQL, params, Long.class);

        return count != null ? count : 0L;
    }

    private static MapSqlParameterSource toInsertParams(OutboxEventRecord event) {
        return new MapSqlParameterSource()
                .addValue("id", event.id())
                .addValue("aggregateType", event.aggregateType())
                .addValue("aggregateId", event.aggregateId())
                .addValue("topic", event.topic())
                .addValue("eventKey", event.eventKey())
                .addValue("eventType", event.eventType())
                .addValue("schemaVersion", event.schemaVersion())
                .addValue("payload", event.payload())
                .addValue("status", event.status().name())
                .addValue("retryCount", event.retryCount())
                .addValue("nextAttemptAt", toUtcOffsetDateTime(event.nextAttemptAt()))
                .addValue("lastError", event.lastError())
                .addValue("occurredAt", toUtcOffsetDateTime(event.occurredAt()))
                .addValue("createdAt", toUtcOffsetDateTime(event.createdAt()))
                .addValue("sentAt", toUtcOffsetDateTime(event.sentAt()));
    }

    private static OffsetDateTime toUtcOffsetDateTime(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

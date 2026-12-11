-- Transactional Outbox table for reliable Kafka event delivery from charging-infrastructure-service.
-- Written atomically inside the same PostgreSQL transaction as station profile/availability mutations,
-- then polled and published asynchronously by OutboxKafkaRelay (never holding DB transactions open
-- across Kafka network I/O).

CREATE TABLE IF NOT EXISTS public.outbox_events (
    id              UUID         PRIMARY KEY,
    aggregate_type  VARCHAR(64)  NOT NULL,
    aggregate_id    UUID         NOT NULL,
    topic           VARCHAR(150) NOT NULL,
    event_key       VARCHAR(100) NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    schema_version  INTEGER      NOT NULL DEFAULT 1,
    payload         JSONB        NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    retry_count     INTEGER      NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    last_error      TEXT,
    occurred_at     TIMESTAMPTZ  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    sent_at         TIMESTAMPTZ,

    CONSTRAINT chk_outbox_events_status
        CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    CONSTRAINT chk_outbox_events_retry_count
        CHECK (retry_count >= 0),
    CONSTRAINT chk_outbox_events_schema_version
        CHECK (schema_version >= 1)
);

CREATE INDEX IF NOT EXISTS idx_outbox_events_pending_poll
    ON public.outbox_events (next_attempt_at ASC, created_at ASC, id ASC)
    WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS idx_outbox_events_aggregate_created
    ON public.outbox_events (aggregate_id, created_at DESC);

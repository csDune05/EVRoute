-- ============================================================================
-- EVRoute AI Assistant Service — Initial Schema (Database: evroute_assistant)
-- PostgreSQL 18+ (gen_random_uuid() built-in)
-- ============================================================================

CREATE TABLE IF NOT EXISTS conversations (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID            NOT NULL,
    title                   VARCHAR(160)    NOT NULL,
    last_message_preview    VARCHAR(240)    NULL,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_conversations_title_not_blank
        CHECK (LENGTH(BTRIM(title)) > 0)
);

CREATE INDEX IF NOT EXISTS idx_conversations_user_updated
    ON conversations (user_id, updated_at DESC);

CREATE TABLE IF NOT EXISTS chat_messages (
    id                          UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id             UUID            NOT NULL,
    role                        VARCHAR(20)     NOT NULL,
    content                     TEXT            NOT NULL,
    tool_traces_json            JSONB           NOT NULL DEFAULT '[]'::jsonb,
    map_actions_json            JSONB           NOT NULL DEFAULT '[]'::jsonb,
    suggested_follow_ups_json   JSONB           NOT NULL DEFAULT '[]'::jsonb,
    provider_used               VARCHAR(40)     NULL,
    latency_ms                  INTEGER         NULL,
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_chat_messages_conversation
        FOREIGN KEY (conversation_id) REFERENCES conversations (id) ON DELETE CASCADE,
    CONSTRAINT ck_chat_messages_role
        CHECK (role IN ('USER', 'ASSISTANT')),
    CONSTRAINT ck_chat_messages_content_not_blank
        CHECK (LENGTH(BTRIM(content)) > 0),
    CONSTRAINT ck_chat_messages_latency_non_negative
        CHECK (latency_ms IS NULL OR latency_ms >= 0)
);

CREATE INDEX IF NOT EXISTS idx_chat_messages_conversation_created
    ON chat_messages (conversation_id, created_at ASC);

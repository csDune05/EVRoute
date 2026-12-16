package com.evroute.assistant.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "chat_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessageJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "conversation_id", nullable = false, updatable = false)
    private UUID conversationId;

    @Column(name = "role", nullable = false, length = 20, updatable = false)
    private String role;

    @Column(name = "content", nullable = false, columnDefinition = "text", updatable = false)
    private String content;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_traces_json", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> toolTracesJson = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "map_actions_json", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> mapActionsJson = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "suggested_follow_ups_json", nullable = false, columnDefinition = "jsonb")
    private List<String> suggestedFollowUpsJson = new ArrayList<>();

    @Column(name = "provider_used", length = 40)
    private String providerUsed;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ChatMessageJpaEntity(
            UUID id,
            UUID conversationId,
            String role,
            String content,
            List<Map<String, Object>> toolTracesJson,
            List<Map<String, Object>> mapActionsJson,
            List<String> suggestedFollowUpsJson,
            String providerUsed,
            Integer latencyMs,
            Instant createdAt
    ) {
        this.id = id;
        this.conversationId = conversationId;
        this.role = role;
        this.content = content;
        this.toolTracesJson = toolTracesJson == null ? new ArrayList<>() : new ArrayList<>(toolTracesJson);
        this.mapActionsJson = mapActionsJson == null ? new ArrayList<>() : new ArrayList<>(mapActionsJson);
        this.suggestedFollowUpsJson = suggestedFollowUpsJson == null
                ? new ArrayList<>()
                : new ArrayList<>(suggestedFollowUpsJson);
        this.providerUsed = providerUsed;
        this.latencyMs = latencyMs;
        this.createdAt = createdAt;
    }
}


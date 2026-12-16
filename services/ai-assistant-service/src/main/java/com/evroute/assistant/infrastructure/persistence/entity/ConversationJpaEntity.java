package com.evroute.assistant.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConversationJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "title", nullable = false, length = 160)
    private String title;

    @Column(name = "last_message_preview", length = 240)
    private String lastMessagePreview;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public ConversationJpaEntity(
            UUID id,
            UUID userId,
            String title,
            String lastMessagePreview,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.lastMessagePreview = lastMessagePreview;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void recordLatestActivity(String preview, Instant updatedAt) {
        this.lastMessagePreview = preview;
        this.updatedAt = updatedAt;
    }
}


package com.evroute.assistant.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Conversation(
        UUID id,
        UUID userId,
        String title,
        String lastMessagePreview,
        Instant createdAt,
        Instant updatedAt
) {
}


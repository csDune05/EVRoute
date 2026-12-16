package com.evroute.assistant.presentation.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ConversationSummaryResponse(
        UUID id,
        String title,
        String lastMessagePreview,
        Instant createdAt,
        Instant updatedAt
) {
}


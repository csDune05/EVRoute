package com.evroute.assistant.presentation.rest.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationDetailResponse(
        UUID id,
        String title,
        List<ConversationMessageResponse> messages,
        Instant createdAt,
        Instant updatedAt
) {

    public ConversationDetailResponse {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }
}


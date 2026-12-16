package com.evroute.assistant.application.dto;

import java.util.UUID;

public record GetConversationQuery(
        UUID conversationId,
        UUID userId
) {
}


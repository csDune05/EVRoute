package com.evroute.assistant.application.dto;

import java.util.UUID;

public record DeleteConversationCommand(
        UUID conversationId,
        UUID userId
) {
}


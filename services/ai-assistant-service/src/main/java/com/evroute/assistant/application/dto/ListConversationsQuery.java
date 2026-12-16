package com.evroute.assistant.application.dto;

import java.util.UUID;

public record ListConversationsQuery(
        UUID userId,
        int limit
) {
}


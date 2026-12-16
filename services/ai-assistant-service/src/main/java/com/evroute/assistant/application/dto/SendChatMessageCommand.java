package com.evroute.assistant.application.dto;

import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.GuestHistoryTurn;

import java.util.List;
import java.util.UUID;

public record SendChatMessageCommand(
        UUID conversationId,
        String message,
        ClientMapContext clientContext,
        List<GuestHistoryTurn> recentHistory,
        AuthenticatedUser authenticatedUser,
        String clientIp,
        String traceId
) {

    public SendChatMessageCommand {
        recentHistory = recentHistory == null ? List.of() : List.copyOf(recentHistory);
    }
}


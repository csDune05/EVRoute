package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MessageRole;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatMessage(
        UUID id,
        UUID conversationId,
        MessageRole role,
        String content,
        List<ToolTrace> toolTraces,
        List<MapAction> mapActions,
        List<String> suggestedFollowUps,
        LlmProviderType providerUsed,
        Integer latencyMs,
        Instant createdAt
) {

    public ChatMessage {
        toolTraces = toolTraces == null ? List.of() : List.copyOf(toolTraces);
        mapActions = mapActions == null ? List.of() : List.copyOf(mapActions);
        suggestedFollowUps = suggestedFollowUps == null ? List.of() : List.copyOf(suggestedFollowUps);
    }
}


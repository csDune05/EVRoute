package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.LlmProviderType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssistantReply(
        UUID conversationId,
        UUID messageId,
        String reply,
        List<ToolTrace> toolTraces,
        List<MapAction> mapActions,
        List<String> suggestedFollowUps,
        LlmProviderType providerUsed,
        int latencyMs,
        Instant createdAt
) {

    public AssistantReply {
        toolTraces = toolTraces == null ? List.of() : List.copyOf(toolTraces);
        mapActions = mapActions == null ? List.of() : List.copyOf(mapActions);
        suggestedFollowUps = suggestedFollowUps == null ? List.of() : List.copyOf(suggestedFollowUps);
    }
}


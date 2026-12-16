package com.evroute.assistant.presentation.rest.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AssistantChatResponse(
        UUID conversationId,
        UUID messageId,
        String reply,
        List<ToolTraceResponse> toolTraces,
        List<MapActionResponse> mapActions,
        List<String> suggestedFollowUps,
        String providerUsed,
        int latencyMs,
        Instant createdAt
) {

    public AssistantChatResponse {
        toolTraces = toolTraces == null ? List.of() : List.copyOf(toolTraces);
        mapActions = mapActions == null ? List.of() : List.copyOf(mapActions);
        suggestedFollowUps = suggestedFollowUps == null ? List.of() : List.copyOf(suggestedFollowUps);
    }
}


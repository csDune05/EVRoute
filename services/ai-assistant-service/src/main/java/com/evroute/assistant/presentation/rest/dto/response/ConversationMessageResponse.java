package com.evroute.assistant.presentation.rest.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationMessageResponse(
        UUID id,
        String role,
        String content,
        List<ToolTraceResponse> toolTraces,
        List<MapActionResponse> mapActions,
        List<String> suggestedFollowUps,
        String providerUsed,
        Integer latencyMs,
        Instant createdAt
) {

    public ConversationMessageResponse {
        toolTraces = toolTraces == null ? List.of() : List.copyOf(toolTraces);
        mapActions = mapActions == null ? List.of() : List.copyOf(mapActions);
        suggestedFollowUps = suggestedFollowUps == null ? List.of() : List.copyOf(suggestedFollowUps);
    }
}


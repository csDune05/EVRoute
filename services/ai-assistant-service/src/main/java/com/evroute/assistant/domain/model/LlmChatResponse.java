package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.LlmProviderType;

import java.util.List;

public record LlmChatResponse(
        String textContent,
        List<LlmToolCall> toolCalls,
        LlmProviderType providerUsed
) {

    public LlmChatResponse {
        toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
    }

    public boolean hasToolCalls() {
        return !toolCalls.isEmpty();
    }
}

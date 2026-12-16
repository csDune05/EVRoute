package com.evroute.assistant.domain.model;

import java.util.List;

public record LlmChatRequest(
        String systemInstruction,
        List<LlmMessage> messages,
        List<LlmToolDefinition> tools
) {

    public LlmChatRequest {
        messages = messages == null ? List.of() : List.copyOf(messages);
        tools = tools == null ? List.of() : List.copyOf(tools);
    }
}

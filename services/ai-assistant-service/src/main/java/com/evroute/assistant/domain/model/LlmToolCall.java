package com.evroute.assistant.domain.model;

import java.util.Map;

public record LlmToolCall(
        String id,
        String name,
        Map<String, Object> arguments,
        String thoughtSignature
) {

    public LlmToolCall(String id, String name, Map<String, Object> arguments) {
        this(id, name, arguments, null);
    }

    public LlmToolCall {
        arguments = arguments == null ? Map.of() : Map.copyOf(arguments);
    }
}

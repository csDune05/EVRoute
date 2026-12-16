package com.evroute.assistant.domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record LlmToolCall(
        String id,
        String name,
        Map<String, Object> arguments
) {

    public LlmToolCall {
        arguments = arguments == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(arguments));
    }
}

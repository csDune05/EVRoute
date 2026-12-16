package com.evroute.assistant.domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record LlmToolDefinition(
        String name,
        String description,
        Map<String, Object> parametersSchema
) {

    public LlmToolDefinition {
        parametersSchema = parametersSchema == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(parametersSchema));
    }
}

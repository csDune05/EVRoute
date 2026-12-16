package com.evroute.assistant.domain.model;

import java.util.List;

public record ToolExecutionOutcome(
        String toolName,
        boolean succeeded,
        String summary,
        String llmPayloadJson,
        List<MapAction> mapActions
) {

    public ToolExecutionOutcome {
        mapActions = mapActions == null ? List.of() : List.copyOf(mapActions);
    }

    public static ToolExecutionOutcome success(
            String toolName,
            String summary,
            String llmPayloadJson,
            List<MapAction> mapActions
    ) {
        return new ToolExecutionOutcome(toolName, true, summary, llmPayloadJson, mapActions);
    }

    public static ToolExecutionOutcome failure(String toolName, String summary, String llmPayloadJson) {
        return new ToolExecutionOutcome(toolName, false, summary, llmPayloadJson, List.of());
    }
}


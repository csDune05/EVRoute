package com.evroute.assistant.domain.model;

public record ToolTrace(
        String toolName,
        String summary,
        boolean succeeded
) {
}

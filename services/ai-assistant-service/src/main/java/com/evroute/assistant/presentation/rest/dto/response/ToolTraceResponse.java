package com.evroute.assistant.presentation.rest.dto.response;

public record ToolTraceResponse(
        String toolName,
        String summary,
        boolean succeeded
) {
}


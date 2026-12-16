package com.evroute.assistant.presentation.rest.dto.response;

public record ValidationErrorResponse(
        String field,
        String message
) {
}

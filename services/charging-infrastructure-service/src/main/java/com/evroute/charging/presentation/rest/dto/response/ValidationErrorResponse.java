package com.evroute.charging.presentation.rest.dto.response;

public record ValidationErrorResponse(
        String field,
        String message
) {
}

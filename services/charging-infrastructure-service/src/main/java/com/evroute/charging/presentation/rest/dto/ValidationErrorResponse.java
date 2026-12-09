package com.evroute.charging.presentation.rest.dto;

public record ValidationErrorResponse(
        String field,
        String message
) {
}

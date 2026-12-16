package com.evroute.assistant.common.error;

public record FieldViolation(
        String field,
        String message
) {
}

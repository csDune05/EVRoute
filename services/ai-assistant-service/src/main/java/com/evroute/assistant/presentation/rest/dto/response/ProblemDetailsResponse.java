package com.evroute.assistant.presentation.rest.dto.response;

import java.util.List;

public record ProblemDetailsResponse(
        String type,
        String title,
        int status,
        String detail,
        String instance,
        String code,
        String traceId,
        List<ValidationErrorResponse> errors
) {

    public ProblemDetailsResponse {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }
}

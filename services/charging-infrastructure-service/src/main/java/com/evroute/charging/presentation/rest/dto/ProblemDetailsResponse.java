package com.evroute.charging.presentation.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

public record ProblemDetailsResponse(
        String type,
        String title,
        int status,
        String detail,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        String instance,
        String code,
        String traceId,
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        List<ValidationErrorResponse> errors
) {

    public ProblemDetailsResponse {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }
}

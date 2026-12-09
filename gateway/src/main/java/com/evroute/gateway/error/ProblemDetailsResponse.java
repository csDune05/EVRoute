package com.evroute.gateway.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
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

    public static ProblemDetailsResponse of(
            GatewayErrorCode errorCode,
            String instance,
            String traceId
    ) {
        return new ProblemDetailsResponse(
                errorCode.problemType(),
                errorCode.title(),
                errorCode.httpStatus(),
                errorCode.defaultMessage(),
                instance,
                errorCode.code(),
                traceId,
                List.of()
        );
    }

    public record ValidationErrorResponse(String field, String message) {
    }
}

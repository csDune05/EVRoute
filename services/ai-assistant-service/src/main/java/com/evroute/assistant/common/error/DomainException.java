package com.evroute.assistant.common.error;

import java.util.List;
import java.util.Objects;

public class DomainException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<FieldViolation> violations;

    public DomainException(ErrorCode errorCode) {
        this(errorCode, errorCode.defaultMessage(), List.of());
    }

    public DomainException(ErrorCode errorCode, String message) {
        this(errorCode, message, List.of());
    }

    public DomainException(ErrorCode errorCode, String message, List<FieldViolation> violations) {
        super(message != null && !message.isBlank() ? message : errorCode.defaultMessage());
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public static DomainException invalidField(String field, String message) {
        return new DomainException(
                CommonErrorCode.INVALID_REQUEST,
                field + ": " + message,
                List.of(new FieldViolation(field, message))
        );
    }

    public static DomainException invalidFields(List<FieldViolation> violations) {
        if (violations == null || violations.isEmpty()) {
            return new DomainException(CommonErrorCode.INVALID_REQUEST);
        }

        FieldViolation first = violations.getFirst();

        return new DomainException(
                CommonErrorCode.INVALID_REQUEST,
                first.field() + ": " + first.message(),
                violations
        );
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public List<FieldViolation> violations() {
        return violations;
    }
}

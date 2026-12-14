package com.evroute.iam.common.error;

import java.util.List;
import java.util.Objects;

public class DomainException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<FieldViolation> violations;

    public DomainException(ErrorCode errorCode) {
        this(errorCode, errorCode.defaultMessage(), List.of());
    }

    public DomainException(ErrorCode errorCode, String detail) {
        this(errorCode, detail, List.of());
    }

    public DomainException(ErrorCode errorCode, String detail, List<FieldViolation> violations) {
        super(detail != null && !detail.isBlank() ? detail : errorCode.defaultMessage());
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public static DomainException invalidField(String field, String message) {
        FieldViolation violation = new FieldViolation(field, message);

        return new DomainException(
                CommonErrorCode.INVALID_REQUEST,
                field + ": " + message,
                List.of(violation)
        );
    }

    public static DomainException invalidFields(List<FieldViolation> violations) {
        List<FieldViolation> safeViolations = violations == null ? List.of() : List.copyOf(violations);
        String detail = safeViolations.isEmpty()
                ? CommonErrorCode.INVALID_REQUEST.defaultMessage()
                : safeViolations.getFirst().field() + ": " + safeViolations.getFirst().message();

        return new DomainException(CommonErrorCode.INVALID_REQUEST, detail, safeViolations);
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public List<FieldViolation> violations() {
        return violations;
    }
}

package com.evroute.charging.common.error;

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
        super(detail);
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

        String detail = violations.size() == 1
                ? violations.getFirst().field() + ": " + violations.getFirst().message()
                : "Request có " + violations.size() + " tham số không hợp lệ.";

        return new DomainException(CommonErrorCode.INVALID_REQUEST, detail, violations);
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public List<FieldViolation> violations() {
        return violations;
    }
}

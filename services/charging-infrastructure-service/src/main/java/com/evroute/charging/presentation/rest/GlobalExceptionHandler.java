package com.evroute.charging.presentation.rest;

import com.evroute.charging.common.constants.TraceConstants;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.ErrorCode;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.dto.response.ValidationErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String NOT_FOUND_PROBLEM_TYPE = "https://evroute.vn/problems/resource-not-found";

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetailsResponse> handleDomainException(
            DomainException ex,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = ex.errorCode();
        List<ValidationErrorResponse> errors = ex.violations().stream()
                .map(GlobalExceptionHandler::toValidationError)
                .toList();

        return buildResponse(errorCode, ex.getMessage(), request, errors);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetailsResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<ValidationErrorResponse> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toValidationError)
                .toList();
        String detail = errors.isEmpty()
                ? CommonErrorCode.INVALID_REQUEST.defaultMessage()
                : errors.getFirst().field() + ": " + errors.getFirst().message();

        return buildResponse(CommonErrorCode.INVALID_REQUEST, detail, request, errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetailsResponse> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        List<ValidationErrorResponse> errors = ex.getConstraintViolations().stream()
                .map(GlobalExceptionHandler::toValidationError)
                .toList();
        String detail = errors.isEmpty()
                ? CommonErrorCode.INVALID_REQUEST.defaultMessage()
                : errors.getFirst().field() + ": " + errors.getFirst().message();

        return buildResponse(CommonErrorCode.INVALID_REQUEST, detail, request, errors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetailsResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        String field = ex.getName();
        String message = describeTypeMismatch(ex.getRequiredType());
        ValidationErrorResponse violation = new ValidationErrorResponse(field, message);

        return buildResponse(
                CommonErrorCode.INVALID_REQUEST,
                field + ": " + message,
                request,
                List.of(violation)
        );
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetailsResponse> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        String field = ex.getParameterName();
        String message = "tham số bắt buộc bị thiếu";

        return buildResponse(
                CommonErrorCode.INVALID_REQUEST,
                field + ": " + message,
                request,
                List.of(new ValidationErrorResponse(field, message))
        );
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ProblemDetailsResponse> handleMissingPart(
            MissingServletRequestPartException ex,
            HttpServletRequest request
    ) {
        String field = ex.getRequestPartName();
        String message = "tệp tải lên bắt buộc bị thiếu";

        return buildResponse(
                CommonErrorCode.INVALID_REQUEST,
                field + ": " + message,
                request,
                List.of(new ValidationErrorResponse(field, message))
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetailsResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request
    ) {
        String message = "dung lượng tệp tải lên vượt quá giới hạn tối đa 5 MB";

        return buildResponse(
                CommonErrorCode.INVALID_REQUEST,
                "file: " + message,
                request,
                List.of(new ValidationErrorResponse("file", message))
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetailsResponse> handleUnreadableMessage(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                CommonErrorCode.INVALID_REQUEST,
                "Nội dung request không hợp lệ hoặc sai định dạng JSON.",
                request,
                List.of()
        );
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetailsResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        ProblemDetailsResponse body = new ProblemDetailsResponse(
                NOT_FOUND_PROBLEM_TYPE,
                "Không tìm thấy tài nguyên",
                HttpStatus.NOT_FOUND.value(),
                "Đường dẫn API được yêu cầu không tồn tại.",
                request != null ? request.getRequestURI() : null,
                CommonErrorCode.INVALID_REQUEST.code(),
                resolveTraceId(request),
                List.of()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetailsResponse> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request
    ) {
        String traceId = resolveTraceId(request);
        log.error("Unhandled exception [traceId={}, path={}]", traceId,
                request != null ? request.getRequestURI() : "unknown", ex);

        ProblemDetailsResponse body = new ProblemDetailsResponse(
                CommonErrorCode.INTERNAL_ERROR.problemType(),
                CommonErrorCode.INTERNAL_ERROR.title(),
                CommonErrorCode.INTERNAL_ERROR.httpStatus(),
                CommonErrorCode.INTERNAL_ERROR.defaultMessage(),
                request != null ? request.getRequestURI() : null,
                CommonErrorCode.INTERNAL_ERROR.code(),
                traceId,
                List.of()
        );

        return ResponseEntity.status(CommonErrorCode.INTERNAL_ERROR.httpStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    private ResponseEntity<ProblemDetailsResponse> buildResponse(
            ErrorCode errorCode,
            String detail,
            HttpServletRequest request,
            List<ValidationErrorResponse> errors
    ) {
        ProblemDetailsResponse body = new ProblemDetailsResponse(
                errorCode.problemType(),
                errorCode.title(),
                errorCode.httpStatus(),
                detail != null && !detail.isBlank() ? detail : errorCode.defaultMessage(),
                request != null ? request.getRequestURI() : null,
                errorCode.code(),
                resolveTraceId(request),
                errors
        );

        return ResponseEntity.status(errorCode.httpStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    private static ValidationErrorResponse toValidationError(FieldViolation violation) {
        return new ValidationErrorResponse(violation.field(), violation.message());
    }

    private static ValidationErrorResponse toValidationError(FieldError fieldError) {
        String message = fieldError.getDefaultMessage() != null
                ? fieldError.getDefaultMessage()
                : "giá trị không hợp lệ";

        return new ValidationErrorResponse(fieldError.getField(), message);
    }

    private static ValidationErrorResponse toValidationError(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() != null ? violation.getPropertyPath().toString() : "parameter";
        int lastDot = path.lastIndexOf('.');
        String field = lastDot >= 0 ? path.substring(lastDot + 1) : path;

        return new ValidationErrorResponse(field, violation.getMessage());
    }

    private static String describeTypeMismatch(Class<?> requiredType) {
        if (requiredType == null) {
            return "sai định dạng kiểu dữ liệu";
        }
        if (UUID.class.equals(requiredType)) {
            return "phải là UUID hợp lệ";
        }
        if (requiredType.isEnum()) {
            String allowed = Arrays.stream(requiredType.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            return "giá trị không hợp lệ; chỉ chấp nhận: " + allowed;
        }
        if (Number.class.isAssignableFrom(requiredType) || requiredType.isPrimitive()) {
            return "phải là giá trị số hợp lệ";
        }

        return "sai định dạng kiểu dữ liệu";
    }

    private static String resolveTraceId(HttpServletRequest request) {
        if (request != null) {
            Object attr = request.getAttribute(TraceConstants.TRACE_ID_ATTRIBUTE);
            if (attr instanceof String traceId && !traceId.isBlank()) {
                return traceId;
            }
        }

        String mdcTrace = MDC.get(TraceConstants.MDC_TRACE_ID_KEY);
        if (mdcTrace != null && !mdcTrace.isBlank()) {
            return mdcTrace;
        }

        return TraceConstants.generateTraceId();
    }
}

package com.evroute.gateway.error;

import com.evroute.gateway.config.TraceConstants;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

@Slf4j
@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetailsResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(GatewayErrorCode.ROUTE_NOT_FOUND, request);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ProblemDetailsResponse> handleUpstreamAccessError(
            ResourceAccessException ex,
            HttpServletRequest request
    ) {
        String traceId = resolveTraceId(request);
        String path = request != null ? request.getRequestURI() : "unknown";
        GatewayErrorCode errorCode = isTimeout(ex)
                ? GatewayErrorCode.GATEWAY_TIMEOUT
                : GatewayErrorCode.SERVICE_UNAVAILABLE;

        log.warn("Upstream call failed [traceId={}, path={}, code={}]: {}",
                traceId, path, errorCode.code(), ex.getMessage());

        return buildResponse(errorCode, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetailsResponse> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request
    ) {
        String traceId = resolveTraceId(request);
        String path = request != null ? request.getRequestURI() : "unknown";

        log.error("Unhandled gateway exception [traceId={}, path={}]", traceId, path, ex);

        return buildResponse(GatewayErrorCode.INTERNAL_ERROR, request);
    }

    private static ResponseEntity<ProblemDetailsResponse> buildResponse(
            GatewayErrorCode errorCode,
            HttpServletRequest request
    ) {
        String instance = request != null ? request.getRequestURI() : null;
        ProblemDetailsResponse body = ProblemDetailsResponse.of(errorCode, instance, resolveTraceId(request));

        return ResponseEntity.status(errorCode.httpStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }

    private static boolean isTimeout(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SocketTimeoutException || current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }

    public static String resolveTraceId(HttpServletRequest request) {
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

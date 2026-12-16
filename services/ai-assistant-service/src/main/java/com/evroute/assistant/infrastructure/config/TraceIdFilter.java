package com.evroute.assistant.infrastructure.config;

import com.evroute.assistant.common.constants.TraceConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String incoming = request.getHeader(TraceConstants.TRACE_ID_HEADER);
        String traceId = TraceConstants.isValidTraceId(incoming)
                ? incoming
                : TraceConstants.generateTraceId();

        long startNanos = System.nanoTime();
        request.setAttribute(TraceConstants.TRACE_ID_ATTRIBUTE, traceId);
        response.setHeader(TraceConstants.TRACE_ID_HEADER, traceId);
        MDC.put(TraceConstants.MDC_TRACE_ID_KEY, traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            log.info(
                    "HTTP {} {} -> {} ({} ms)",
                    request.getMethod(),
                    request.getRequestURI(),
                    response.getStatus(),
                    durationMs
            );
            MDC.remove(TraceConstants.MDC_TRACE_ID_KEY);
        }
    }
}

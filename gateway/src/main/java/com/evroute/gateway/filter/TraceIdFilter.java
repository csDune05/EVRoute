package com.evroute.gateway.filter;

import com.evroute.gateway.config.TraceConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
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
        String traceId = resolveOrGenerateTraceId(request);
        long startNanos = System.nanoTime();

        request.setAttribute(TraceConstants.TRACE_ID_ATTRIBUTE, traceId);
        response.setHeader(TraceConstants.TRACE_ID_HEADER, traceId);
        MDC.put(TraceConstants.MDC_TRACE_ID_KEY, traceId);

        HttpServletRequest wrappedRequest = new TraceIdRequestWrapper(request, traceId);
        try {
            filterChain.doFilter(wrappedRequest, response);
        } finally {
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            log.info("Gateway {} {} -> {} ({} ms)",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), elapsedMs);
            MDC.remove(TraceConstants.MDC_TRACE_ID_KEY);
        }
    }

    private static String resolveOrGenerateTraceId(HttpServletRequest request) {
        String incoming = request.getHeader(TraceConstants.TRACE_ID_HEADER);
        if (incoming != null && !incoming.isBlank()) {
            String trimmed = incoming.trim();
            return trimmed.length() <= TraceConstants.MAX_TRACE_ID_LENGTH
                    ? trimmed
                    : trimmed.substring(0, TraceConstants.MAX_TRACE_ID_LENGTH);
        }

        return TraceConstants.generateTraceId();
    }

    private static final class TraceIdRequestWrapper extends HttpServletRequestWrapper {

        private final String traceId;

        private TraceIdRequestWrapper(HttpServletRequest request, String traceId) {
            super(request);
            this.traceId = traceId;
        }

        @Override
        public String getHeader(String name) {
            if (TraceConstants.TRACE_ID_HEADER.equalsIgnoreCase(name)) {
                return traceId;
            }

            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (TraceConstants.TRACE_ID_HEADER.equalsIgnoreCase(name)) {
                return Collections.enumeration(List.of(traceId));
            }

            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new LinkedHashSet<>();
            Enumeration<String> existing = super.getHeaderNames();
            if (existing != null) {
                while (existing.hasMoreElements()) {
                    names.add(existing.nextElement());
                }
            }

            boolean present = names.stream()
                    .anyMatch(TraceConstants.TRACE_ID_HEADER::equalsIgnoreCase);
            if (!present) {
                names.add(TraceConstants.TRACE_ID_HEADER);
            }

            return Collections.enumeration(names);
        }
    }
}

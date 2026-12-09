package com.evroute.charging.infrastructure.config;

import com.evroute.charging.common.constants.TraceConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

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

        request.setAttribute(TraceConstants.TRACE_ID_ATTRIBUTE, traceId);
        response.setHeader(TraceConstants.TRACE_ID_HEADER, traceId);
        MDC.put(TraceConstants.MDC_TRACE_ID_KEY, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(TraceConstants.MDC_TRACE_ID_KEY);
        }
    }
}

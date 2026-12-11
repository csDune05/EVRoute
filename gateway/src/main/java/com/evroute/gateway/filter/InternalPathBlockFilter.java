package com.evroute.gateway.filter;

import com.evroute.gateway.error.GatewayErrorCode;
import com.evroute.gateway.error.GatewayExceptionHandler;
import com.evroute.gateway.error.ProblemDetailsResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
@RequiredArgsConstructor
public class InternalPathBlockFilter extends OncePerRequestFilter {

    private static final String INTERNAL_SEGMENT = "/internal";

    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (isInternalPath(uri)) {
            String traceId = GatewayExceptionHandler.resolveTraceId(request);
            log.warn("Blocked external access to internal path [traceId={}, path={}]", traceId, uri);

            ProblemDetailsResponse body = ProblemDetailsResponse.of(
                    GatewayErrorCode.INTERNAL_ACCESS_DENIED, uri, traceId
            );
            response.setStatus(GatewayErrorCode.INTERNAL_ACCESS_DENIED.httpStatus());
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), body);

            return;
        }

        filterChain.doFilter(request, response);
    }

    static boolean isInternalPath(String uri) {
        if (uri == null || uri.isBlank()) {
            return false;
        }

        String normalized = uri.toLowerCase(Locale.ROOT);
        return normalized.equals(INTERNAL_SEGMENT)
                || normalized.startsWith(INTERNAL_SEGMENT + "/")
                || normalized.contains(INTERNAL_SEGMENT + "/")
                || normalized.endsWith(INTERNAL_SEGMENT);
    }
}

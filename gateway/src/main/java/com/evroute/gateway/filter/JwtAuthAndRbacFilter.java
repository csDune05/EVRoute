package com.evroute.gateway.filter;

import com.evroute.gateway.config.GatewayProperties;
import com.evroute.gateway.error.GatewayErrorCode;
import com.evroute.gateway.error.GatewayExceptionHandler;
import com.evroute.gateway.error.ProblemDetailsResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 3)
public class JwtAuthAndRbacFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_EMAIL_HEADER = "X-User-Email";
    private static final String USER_ROLE_HEADER = "X-User-Role";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final int MIN_SECRET_BYTES = 32;

    private static final Set<String> STRIPPED_IDENTITY_HEADERS = Set.of(
            USER_ID_HEADER.toLowerCase(Locale.ROOT),
            USER_EMAIL_HEADER.toLowerCase(Locale.ROOT),
            USER_ROLE_HEADER.toLowerCase(Locale.ROOT)
    );

    private final SecretKey secretKey;
    private final Clock clock;
    private final ObjectMapper objectMapper;

    public JwtAuthAndRbacFilter(
            GatewayProperties properties,
            Clock clock,
            ObjectMapper objectMapper
    ) {
        byte[] keyBytes = properties.jwt().secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("Gateway JWT secret must be at least 32 bytes for HS256.");
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        Optional<VerifiedIdentity> identity = extractAndVerifyJwt(request);

        if (isAdminOnlyPath(uri)) {
            if (identity.isEmpty()) {
                writeProblem(request, response, GatewayErrorCode.AUTH_REQUIRED);
                return;
            }
            if (!ROLE_ADMIN.equalsIgnoreCase(identity.get().role())) {
                writeProblem(request, response, GatewayErrorCode.FORBIDDEN);
                return;
            }
        } else if (isAuthenticatedPath(uri) && identity.isEmpty()) {
            writeProblem(request, response, GatewayErrorCode.AUTH_REQUIRED);
            return;
        }

        HttpServletRequest sanitizedRequest = new IdentityHeaderRequestWrapper(request, identity.orElse(null));
        filterChain.doFilter(sanitizedRequest, response);
    }

    private Optional<VerifiedIdentity> extractAndVerifyJwt(HttpServletRequest request) {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return Optional.empty();
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return Optional.empty();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String userId = claims.getSubject();
            String role = claims.get("role", String.class);
            String email = claims.get("email", String.class);
            if (userId == null || userId.isBlank() || role == null || role.isBlank()) {
                return Optional.empty();
            }

            return Optional.of(new VerifiedIdentity(userId, email, role));
        } catch (JwtException | IllegalArgumentException ex) {
            log.debug("Rejected invalid/expired Bearer token on path={}: {}", request.getRequestURI(), ex.getMessage());
            return Optional.empty();
        }
    }

    private void writeProblem(
            HttpServletRequest request,
            HttpServletResponse response,
            GatewayErrorCode errorCode
    ) throws IOException {
        String traceId = GatewayExceptionHandler.resolveTraceId(request);
        ProblemDetailsResponse body = ProblemDetailsResponse.of(errorCode, request.getRequestURI(), traceId);

        response.setStatus(errorCode.httpStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }

    static boolean isAdminOnlyPath(String uri) {
        if (uri == null || uri.isBlank()) {
            return false;
        }

        String normalized = uri.toLowerCase(Locale.ROOT);
        return normalized.contains("/api/v1/admin/")
                || normalized.endsWith("/api/v1/admin");
    }

    static boolean isAuthenticatedPath(String uri) {
        if (uri == null || uri.isBlank()) {
            return false;
        }

        String normalized = uri.toLowerCase(Locale.ROOT);
        return normalized.equals("/iam/api/v1/users/me")
                || normalized.startsWith("/iam/api/v1/users/me/")
                || normalized.equals("/iam/api/v1/auth/logout-all")
                || normalized.equals("/assistant/api/v1/conversations")
                || normalized.startsWith("/assistant/api/v1/conversations/");
    }

    private record VerifiedIdentity(String userId, String email, String role) {
    }

    private static final class IdentityHeaderRequestWrapper extends HttpServletRequestWrapper {

        private final Map<String, String> injectedHeaders;

        private IdentityHeaderRequestWrapper(HttpServletRequest request, VerifiedIdentity identity) {
            super(request);
            Map<String, String> headers = new LinkedHashMap<>();
            if (identity != null) {
                headers.put(USER_ID_HEADER, identity.userId());
                headers.put(USER_ROLE_HEADER, identity.role());
                if (identity.email() != null && !identity.email().isBlank()) {
                    headers.put(USER_EMAIL_HEADER, identity.email());
                }
            }
            this.injectedHeaders = Collections.unmodifiableMap(headers);
        }

        @Override
        public String getHeader(String name) {
            if (name == null) {
                return null;
            }

            if (isIdentityHeader(name)) {
                return findInjectedValue(name);
            }

            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (name != null && isIdentityHeader(name)) {
                String value = findInjectedValue(name);
                return value != null
                        ? Collections.enumeration(List.of(value))
                        : Collections.emptyEnumeration();
            }

            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>();
            Enumeration<String> original = super.getHeaderNames();
            while (original.hasMoreElements()) {
                String headerName = original.nextElement();
                if (!isIdentityHeader(headerName)) {
                    names.add(headerName);
                }
            }
            names.addAll(injectedHeaders.keySet());

            return Collections.enumeration(names);
        }

        private static boolean isIdentityHeader(String name) {
            return STRIPPED_IDENTITY_HEADERS.contains(name.toLowerCase(Locale.ROOT));
        }

        private String findInjectedValue(String name) {
            for (Map.Entry<String, String> entry : injectedHeaders.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(name)) {
                    return entry.getValue();
                }
            }

            return null;
        }
    }
}

package com.evroute.iam.infrastructure.security;

import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.domain.port.out.AccessTokenPort;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class RequestIdentityContextFilter extends OncePerRequestFilter {

    private final ObjectProvider<AccessTokenPort> accessTokenPortProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Optional<AuthenticatedActor> actor = resolveFromBearerHeader(request)
                .or(() -> resolveFromGatewayHeaders(request));

        actor.ifPresent(resolved -> {
            request.setAttribute(IdentityHeaderConstants.ATTR_USER_ID, resolved.userId());
            request.setAttribute(IdentityHeaderConstants.ATTR_USER_EMAIL, resolved.email());
            request.setAttribute(IdentityHeaderConstants.ATTR_USER_ROLE, resolved.role());
        });

        filterChain.doFilter(request, response);
    }

    private Optional<AuthenticatedActor> resolveFromBearerHeader(HttpServletRequest request) {
        String authorization = request.getHeader(IdentityHeaderConstants.AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith(IdentityHeaderConstants.BEARER_PREFIX)) {
            return Optional.empty();
        }

        String token = authorization.substring(IdentityHeaderConstants.BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return Optional.empty();
        }

        AccessTokenPort accessTokenPort = accessTokenPortProvider.getIfAvailable();
        if (accessTokenPort == null) {
            return Optional.empty();
        }

        return accessTokenPort.parseAndVerify(token);
    }

    private Optional<AuthenticatedActor> resolveFromGatewayHeaders(HttpServletRequest request) {
        String userIdHeader = request.getHeader(IdentityHeaderConstants.USER_ID_HEADER);
        String roleHeader = request.getHeader(IdentityHeaderConstants.USER_ROLE_HEADER);
        if (userIdHeader == null || userIdHeader.isBlank() || roleHeader == null || roleHeader.isBlank()) {
            return Optional.empty();
        }

        try {
            UUID userId = UUID.fromString(userIdHeader.trim());
            UserRole role = UserRole.valueOf(roleHeader.trim());
            String email = request.getHeader(IdentityHeaderConstants.USER_EMAIL_HEADER);

            return Optional.of(new AuthenticatedActor(userId, email, role));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}

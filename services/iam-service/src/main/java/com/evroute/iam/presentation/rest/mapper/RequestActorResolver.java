package com.evroute.iam.presentation.rest.mapper;

import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class RequestActorResolver {

    public AuthenticatedActor requireAuthenticated(HttpServletRequest request) {
        if (request == null) {
            throw new DomainException(IamErrorCode.AUTH_REQUIRED);
        }

        Object userIdAttr = request.getAttribute(IdentityHeaderConstants.ATTR_USER_ID);
        Object roleAttr = request.getAttribute(IdentityHeaderConstants.ATTR_USER_ROLE);
        Object emailAttr = request.getAttribute(IdentityHeaderConstants.ATTR_USER_EMAIL);

        if (userIdAttr instanceof UUID userId && roleAttr instanceof UserRole role) {
            String email = emailAttr instanceof String value ? value : null;
            return new AuthenticatedActor(userId, email, role);
        }

        return resolveFromGatewayHeadersFallback(request);
    }

    public AuthenticatedActor requireAdmin(HttpServletRequest request) {
        AuthenticatedActor actor = requireAuthenticated(request);
        if (!actor.isAdmin()) {
            throw new DomainException(IamErrorCode.FORBIDDEN);
        }

        return actor;
    }

    private AuthenticatedActor resolveFromGatewayHeadersFallback(HttpServletRequest request) {
        String userIdHeader = request.getHeader(IdentityHeaderConstants.USER_ID_HEADER);
        String roleHeader = request.getHeader(IdentityHeaderConstants.USER_ROLE_HEADER);
        if (userIdHeader == null || userIdHeader.isBlank() || roleHeader == null || roleHeader.isBlank()) {
            throw new DomainException(IamErrorCode.AUTH_REQUIRED);
        }

        try {
            UUID userId = UUID.fromString(userIdHeader.trim());
            UserRole role = UserRole.valueOf(roleHeader.trim());
            String email = request.getHeader(IdentityHeaderConstants.USER_EMAIL_HEADER);

            return new AuthenticatedActor(userId, email, role);
        } catch (IllegalArgumentException ex) {
            throw new DomainException(IamErrorCode.AUTH_REQUIRED);
        }
    }
}

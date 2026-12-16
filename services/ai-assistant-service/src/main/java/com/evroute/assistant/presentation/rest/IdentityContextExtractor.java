package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.common.constants.IdentityHeaderConstants;
import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class IdentityContextExtractor {

    public Optional<AuthenticatedUser> extractOptionalUser(HttpServletRequest request) {
        String rawUserId = request.getHeader(IdentityHeaderConstants.USER_ID_HEADER);
        if (rawUserId == null || rawUserId.isBlank()) {
            return Optional.empty();
        }

        try {
            UUID userId = UUID.fromString(rawUserId.trim());
            String email = request.getHeader(IdentityHeaderConstants.USER_EMAIL_HEADER);
            String role = request.getHeader(IdentityHeaderConstants.USER_ROLE_HEADER);
            String authHeader = request.getHeader(IdentityHeaderConstants.AUTHORIZATION_HEADER);
            return Optional.of(new AuthenticatedUser(userId, email, role, authHeader));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public AuthenticatedUser requireUser(HttpServletRequest request) {
        return extractOptionalUser(request)
                .orElseThrow(() -> new DomainException(CommonErrorCode.UNAUTHORIZED));
    }

    public String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader(IdentityHeaderConstants.FORWARDED_FOR_HEADER);
        if (forwarded != null && !forwarded.isBlank()) {
            int commaIdx = forwarded.indexOf(',');
            return (commaIdx >= 0 ? forwarded.substring(0, commaIdx) : forwarded).trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    public String resolveTraceId(HttpServletRequest request) {
        Object attr = request.getAttribute(TraceConstants.TRACE_ID_ATTRIBUTE);
        if (attr instanceof String traceId && !traceId.isBlank()) {
            return traceId;
        }
        String header = request.getHeader(TraceConstants.TRACE_ID_HEADER);
        if (header != null && !header.isBlank()) {
            return header.trim();
        }
        return TraceConstants.generateTraceId();
    }
}


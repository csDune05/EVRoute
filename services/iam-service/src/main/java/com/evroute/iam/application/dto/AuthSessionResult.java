package com.evroute.iam.application.dto;

import com.evroute.iam.domain.model.entity.UserAccount;

public record AuthSessionResult(
        String tokenType,
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        UserAccount user
) {
}

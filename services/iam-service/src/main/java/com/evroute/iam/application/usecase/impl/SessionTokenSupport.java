package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.GeneratedRefreshToken;
import com.evroute.iam.domain.port.out.AccessTokenPort;
import com.evroute.iam.domain.port.out.RefreshTokenGeneratorPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
class SessionTokenSupport {

    private final AccessTokenPort accessTokenPort;
    private final RefreshTokenGeneratorPort refreshTokenGeneratorPort;
    private final RefreshTokenPort refreshTokenPort;

    IssuedSession issueSession(UserAccount account, String userAgent, Instant now) {
        String accessToken = accessTokenPort.issueAccessToken(account, now);
        GeneratedRefreshToken generated = refreshTokenGeneratorPort.generate();
        Instant expiresAt = now.plus(refreshTokenGeneratorPort.refreshTokenTtl());

        RefreshTokenSession session = new RefreshTokenSession(
                UUID.randomUUID(),
                account.id(),
                generated.tokenHash(),
                expiresAt,
                null,
                null,
                userAgent,
                now
        );

        RefreshTokenSession savedSession = refreshTokenPort.save(session);
        AuthSessionResult result = new AuthSessionResult(
                IamDefaults.TOKEN_TYPE_BEARER,
                accessToken,
                generated.rawToken(),
                accessTokenPort.accessTokenTtlSeconds(),
                account
        );

        return new IssuedSession(savedSession, result);
    }

    record IssuedSession(RefreshTokenSession session, AuthSessionResult result) {
    }
}

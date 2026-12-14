package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.RefreshSessionCommand;
import com.evroute.iam.application.usecase.RefreshTokenUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.RefreshTokenGeneratorPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenUseCaseImpl implements RefreshTokenUseCase {

    private final RefreshTokenGeneratorPort refreshTokenGeneratorPort;
    private final RefreshTokenPort refreshTokenPort;
    private final UserAccountPort userAccountPort;
    private final SessionTokenSupport sessionTokenSupport;
    private final Clock clock;

    @Override
    @Transactional
    public AuthSessionResult execute(RefreshSessionCommand command) {
        if (command.rawRefreshToken() == null || command.rawRefreshToken().isBlank()) {
            throw new DomainException(IamErrorCode.INVALID_REFRESH_TOKEN);
        }

        Instant now = Instant.now(clock);
        String tokenHash = refreshTokenGeneratorPort.hashRawToken(command.rawRefreshToken());
        RefreshTokenSession existing = refreshTokenPort.findByTokenHash(tokenHash)
                .orElseThrow(() -> new DomainException(IamErrorCode.INVALID_REFRESH_TOKEN));

        if (existing.isRevoked()) {
            log.warn("Detected reuse of revoked refresh token for userId={}; revoking active sessions.", existing.userId());
            refreshTokenPort.revokeAllActiveByUserId(existing.userId(), now);
            throw new DomainException(IamErrorCode.INVALID_REFRESH_TOKEN);
        }

        if (existing.isExpiredAt(now)) {
            refreshTokenPort.save(existing.revoke(now, null));
            throw new DomainException(IamErrorCode.INVALID_REFRESH_TOKEN);
        }

        UserAccount account = userAccountPort.findById(existing.userId())
                .orElseThrow(() -> new DomainException(IamErrorCode.INVALID_REFRESH_TOKEN));

        if (!account.isActive()) {
            refreshTokenPort.revokeAllActiveByUserId(account.id(), now);
            throw new DomainException(IamErrorCode.ACCOUNT_LOCKED);
        }

        SessionTokenSupport.IssuedSession rotated = sessionTokenSupport.issueSession(
                account,
                command.userAgent(),
                now
        );
        refreshTokenPort.save(existing.revoke(now, rotated.session().id()));

        return rotated.result();
    }
}

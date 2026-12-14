package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.LogoutAllSessionsUseCase;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LogoutAllSessionsUseCaseImpl implements LogoutAllSessionsUseCase {

    private final RefreshTokenPort refreshTokenPort;
    private final Clock clock;

    @Override
    @Transactional
    public void execute(UUID userId) {
        refreshTokenPort.revokeAllActiveByUserId(userId, Instant.now(clock));
    }
}

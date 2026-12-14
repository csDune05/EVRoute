package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.LogoutCommand;
import com.evroute.iam.application.usecase.LogoutUseCase;
import com.evroute.iam.domain.port.out.RefreshTokenGeneratorPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LogoutUseCaseImpl implements LogoutUseCase {

    private final RefreshTokenGeneratorPort refreshTokenGeneratorPort;
    private final RefreshTokenPort refreshTokenPort;
    private final Clock clock;

    @Override
    @Transactional
    public void execute(LogoutCommand command) {
        if (command == null || command.rawRefreshToken() == null || command.rawRefreshToken().isBlank()) {
            return;
        }

        String tokenHash = refreshTokenGeneratorPort.hashRawToken(command.rawRefreshToken());
        refreshTokenPort.findByTokenHash(tokenHash)
                .filter(session -> !session.isRevoked())
                .ifPresent(session -> refreshTokenPort.save(session.revoke(Instant.now(clock), null)));
    }
}

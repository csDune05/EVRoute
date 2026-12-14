package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.model.entity.RefreshTokenSession;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenPort {

    Optional<RefreshTokenSession> findByTokenHash(String tokenHash);

    RefreshTokenSession save(RefreshTokenSession session);

    int revokeAllActiveByUserId(UUID userId, Instant revokedAt);
}

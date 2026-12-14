package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.infrastructure.persistence.entity.RefreshTokenJpaEntity;
import com.evroute.iam.infrastructure.persistence.repository.RefreshTokenJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RefreshTokenPersistenceAdapter implements RefreshTokenPort {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    @Override
    public Optional<RefreshTokenSession> findByTokenHash(String tokenHash) {
        return refreshTokenJpaRepository.findByTokenHash(tokenHash)
                .map(RefreshTokenJpaEntity::toDomain);
    }

    @Override
    public RefreshTokenSession save(RefreshTokenSession session) {
        RefreshTokenJpaEntity saved = refreshTokenJpaRepository.save(RefreshTokenJpaEntity.fromDomain(session));

        return saved.toDomain();
    }

    @Override
    public int revokeAllActiveByUserId(UUID userId, Instant revokedAt) {
        return refreshTokenJpaRepository.revokeAllActiveByUserId(userId, revokedAt);
    }
}

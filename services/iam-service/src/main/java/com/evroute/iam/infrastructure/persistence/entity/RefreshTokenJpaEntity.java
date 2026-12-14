package com.evroute.iam.infrastructure.persistence.entity;

import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshTokenJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "replaced_by_token_id")
    private UUID replacedByTokenId;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static RefreshTokenJpaEntity fromDomain(RefreshTokenSession session) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.id = session.id();
        entity.userId = session.userId();
        entity.tokenHash = session.tokenHash();
        entity.expiresAt = session.expiresAt();
        entity.revokedAt = session.revokedAt();
        entity.replacedByTokenId = session.replacedByTokenId();
        entity.userAgent = session.userAgent();
        entity.createdAt = session.createdAt();

        return entity;
    }

    public RefreshTokenSession toDomain() {
        return new RefreshTokenSession(
                id,
                userId,
                tokenHash,
                expiresAt,
                revokedAt,
                replacedByTokenId,
                userAgent,
                createdAt
        );
    }
}

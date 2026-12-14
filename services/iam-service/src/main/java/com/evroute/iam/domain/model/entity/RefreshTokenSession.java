package com.evroute.iam.domain.model.entity;

import com.evroute.iam.common.error.DomainException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record RefreshTokenSession(
        UUID id,
        UUID userId,
        String tokenHash,
        Instant expiresAt,
        Instant revokedAt,
        UUID replacedByTokenId,
        String userAgent,
        Instant createdAt
) {

    public RefreshTokenSession {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        if (tokenHash == null || tokenHash.isBlank()) {
            throw DomainException.invalidField("tokenHash", "không được để trống");
        }
        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        if (!expiresAt.isAfter(createdAt)) {
            throw DomainException.invalidField("expiresAt", "phải lớn hơn thời điểm tạo");
        }
        userAgent = (userAgent == null || userAgent.isBlank()) ? null : userAgent.trim();
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpiredAt(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean isUsableAt(Instant now) {
        return !isRevoked() && !isExpiredAt(now);
    }

    public RefreshTokenSession revoke(Instant now, UUID replacementId) {
        return new RefreshTokenSession(
                id,
                userId,
                tokenHash,
                expiresAt,
                now,
                replacementId,
                userAgent,
                createdAt
        );
    }
}

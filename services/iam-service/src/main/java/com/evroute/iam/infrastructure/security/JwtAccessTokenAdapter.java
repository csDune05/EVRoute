package com.evroute.iam.infrastructure.security;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.domain.port.out.AccessTokenPort;
import com.evroute.iam.infrastructure.config.IamProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Component
public class JwtAccessTokenAdapter implements AccessTokenPort {

    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_FULL_NAME = "fullName";
    private static final String CLAIM_ROLE = "role";
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey secretKey;
    private final String issuer;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtAccessTokenAdapter(IamProperties properties, Clock clock) {
        IamProperties.JwtProperties jwt = properties.jwt();
        byte[] keyBytes = jwt.secret().getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes for HS256.");
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.issuer = jwt.issuer();
        this.accessTokenTtl = jwt.accessTokenTtl();
        this.clock = clock;
    }

    @Override
    public String issueAccessToken(UserAccount account, Instant issuedAt) {
        Instant expiresAt = issuedAt.plus(accessTokenTtl);

        return Jwts.builder()
                .issuer(issuer)
                .subject(account.id().toString())
                .claim(CLAIM_EMAIL, account.email())
                .claim(CLAIM_FULL_NAME, account.fullName())
                .claim(CLAIM_ROLE, account.role().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
    }

    @Override
    public Optional<AuthenticatedActor> parseAndVerify(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            return Optional.empty();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(accessToken)
                    .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get(CLAIM_EMAIL, String.class);
            UserRole role = UserRole.valueOf(claims.get(CLAIM_ROLE, String.class));

            return Optional.of(new AuthenticatedActor(userId, email, role));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    @Override
    public long accessTokenTtlSeconds() {
        return accessTokenTtl.toSeconds();
    }
}

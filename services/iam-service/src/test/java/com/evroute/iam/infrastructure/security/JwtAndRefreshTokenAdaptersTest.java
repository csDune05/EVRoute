package com.evroute.iam.infrastructure.security;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;
import com.evroute.iam.domain.model.valueobject.GeneratedRefreshToken;
import com.evroute.iam.infrastructure.config.IamProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAndRefreshTokenAdaptersTest {

    private static final String TEST_SECRET = "evroute-unit-test-secret-key-minimum-32-bytes-long";
    private static final Instant ISSUED_AT = Instant.parse("2026-12-14T10:00:00Z");

    @Test
    void jwtAccessTokenAdapter_shouldIssueVerifyAndRejectExpiredOrTamperedTokens() {
        IamProperties properties = new IamProperties(
                new IamProperties.JwtProperties(TEST_SECRET, "evroute-iam", Duration.ofMinutes(30), Duration.ofDays(7)),
                null,
                new IamProperties.CorsProperties(List.of())
        );

        UUID userId = UUID.randomUUID();
        UserAccount account = new UserAccount(
                userId,
                "driver@evroute.vn",
                "$2a$10$hash",
                "Nguyễn Văn A",
                null,
                UserRole.USER,
                UserStatus.ACTIVE,
                null,
                ISSUED_AT,
                ISSUED_AT
        );

        JwtAccessTokenAdapter activeClockAdapter = new JwtAccessTokenAdapter(
                properties,
                Clock.fixed(ISSUED_AT.plusSeconds(60), ZoneOffset.UTC)
        );

        String token = activeClockAdapter.issueAccessToken(account, ISSUED_AT);
        Optional<AuthenticatedActor> parsed = activeClockAdapter.parseAndVerify(token);

        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(userId);
        assertThat(parsed.get().email()).isEqualTo("driver@evroute.vn");
        assertThat(parsed.get().role()).isEqualTo(UserRole.USER);
        assertThat(activeClockAdapter.parseAndVerify(token + "tampered")).isEmpty();

        JwtAccessTokenAdapter expiredClockAdapter = new JwtAccessTokenAdapter(
                properties,
                Clock.fixed(ISSUED_AT.plus(Duration.ofMinutes(31)), ZoneOffset.UTC)
        );
        assertThat(expiredClockAdapter.parseAndVerify(token)).isEmpty();
    }

    @Test
    void secureRefreshTokenGenerator_shouldProduceUniqueTokensAndDeterministicSha256Hex() {
        IamProperties properties = new IamProperties(
                new IamProperties.JwtProperties(TEST_SECRET, "evroute-iam", Duration.ofMinutes(30), Duration.ofDays(7)),
                null,
                new IamProperties.CorsProperties(List.of())
        );
        SecureRefreshTokenGeneratorAdapter generator = new SecureRefreshTokenGeneratorAdapter(properties);

        GeneratedRefreshToken first = generator.generate();
        GeneratedRefreshToken second = generator.generate();

        assertThat(first.rawToken()).isNotEqualTo(second.rawToken());
        assertThat(first.tokenHash()).hasSize(64);
        assertThat(generator.hashRawToken(first.rawToken())).isEqualTo(first.tokenHash());
    }
}

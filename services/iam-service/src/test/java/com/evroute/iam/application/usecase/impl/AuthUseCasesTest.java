package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.LoginCommand;
import com.evroute.iam.application.dto.LogoutCommand;
import com.evroute.iam.application.dto.RefreshSessionCommand;
import com.evroute.iam.application.dto.RegisterCommand;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.GeneratedRefreshToken;
import com.evroute.iam.domain.port.out.AccessTokenPort;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.RefreshTokenGeneratorPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T10:30:00Z");

    @Mock
    private UserAccountPort userAccountPort;

    @Mock
    private PasswordHasherPort passwordHasherPort;

    @Mock
    private AccessTokenPort accessTokenPort;

    @Mock
    private RefreshTokenGeneratorPort refreshTokenGeneratorPort;

    @Mock
    private RefreshTokenPort refreshTokenPort;

    private RegisterUserUseCaseImpl registerUseCase;
    private LoginUserUseCaseImpl loginUseCase;
    private RefreshTokenUseCaseImpl refreshUseCase;
    private LogoutUseCaseImpl logoutUseCase;
    private LogoutAllSessionsUseCaseImpl logoutAllUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        SessionTokenSupport tokenSupport = new SessionTokenSupport(
                accessTokenPort,
                refreshTokenGeneratorPort,
                refreshTokenPort
        );

        registerUseCase = new RegisterUserUseCaseImpl(userAccountPort, passwordHasherPort, tokenSupport, clock);
        loginUseCase = new LoginUserUseCaseImpl(userAccountPort, passwordHasherPort, tokenSupport, clock);
        refreshUseCase = new RefreshTokenUseCaseImpl(
                refreshTokenGeneratorPort,
                refreshTokenPort,
                userAccountPort,
                tokenSupport,
                clock
        );
        logoutUseCase = new LogoutUseCaseImpl(refreshTokenGeneratorPort, refreshTokenPort, clock);
        logoutAllUseCase = new LogoutAllSessionsUseCaseImpl(refreshTokenPort, clock);
    }

    @Test
    void register_shouldCreateUserAndIssueTokens() {
        when(userAccountPort.existsByEmail("driver@evroute.vn")).thenReturn(false);
        when(passwordHasherPort.hash("Password123")).thenReturn("$2a$10$hash");
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        mockTokenIssuance("jwt-access-1", "raw-refresh-1", "a".repeat(64));

        AuthSessionResult result = registerUseCase.execute(new RegisterCommand(
                "  Driver@EVRoute.VN ",
                "Password123",
                "Nguyễn Văn A",
                "0912345678",
                "Chrome"
        ));

        assertThat(result.tokenType()).isEqualTo("Bearer");
        assertThat(result.accessToken()).isEqualTo("jwt-access-1");
        assertThat(result.refreshToken()).isEqualTo("raw-refresh-1");
        assertThat(result.user().email()).isEqualTo("driver@evroute.vn");
        assertThat(result.user().role()).isEqualTo(UserRole.USER);
    }

    @Test
    void register_shouldThrowConflictWhenEmailAlreadyExists() {
        when(userAccountPort.existsByEmail("driver@evroute.vn")).thenReturn(true);

        assertThatThrownBy(() -> registerUseCase.execute(new RegisterCommand(
                "driver@evroute.vn",
                "Password123",
                "Nguyễn Văn A",
                null,
                null
        )))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.EMAIL_ALREADY_EXISTS));
    }

    @Test
    void login_shouldAuthenticateActiveUserAndRejectLockedUser() {
        UserAccount activeUser = buildAccount(UserStatus.ACTIVE);
        when(userAccountPort.findByEmail("driver@evroute.vn")).thenReturn(Optional.of(activeUser));
        when(passwordHasherPort.matches("Password123", activeUser.passwordHash())).thenReturn(true);
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
        mockTokenIssuance("jwt-login", "raw-refresh-login", "b".repeat(64));

        AuthSessionResult result = loginUseCase.execute(new LoginCommand("driver@evroute.vn", "Password123", "iOS"));

        assertThat(result.accessToken()).isEqualTo("jwt-login");
        assertThat(result.user().lastLoginAt()).isEqualTo(FIXED_NOW);

        UserAccount lockedUser = activeUser.withStatus(UserStatus.LOCKED, FIXED_NOW);
        when(userAccountPort.findByEmail("driver@evroute.vn")).thenReturn(Optional.of(lockedUser));

        assertThatThrownBy(() -> loginUseCase.execute(new LoginCommand("driver@evroute.vn", "Password123", "iOS")))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.ACCOUNT_LOCKED));
    }

    @Test
    void refresh_shouldRotateTokenAndDetectRevokedReuse() {
        UserAccount user = buildAccount(UserStatus.ACTIVE);
        RefreshTokenSession oldSession = new RefreshTokenSession(
                UUID.randomUUID(),
                user.id(),
                "old-hash",
                FIXED_NOW.plus(Duration.ofDays(2)),
                null,
                null,
                "Chrome",
                FIXED_NOW.minus(Duration.ofDays(1))
        );

        when(refreshTokenGeneratorPort.hashRawToken("raw-old-refresh-token")).thenReturn("old-hash");
        when(refreshTokenPort.findByTokenHash("old-hash")).thenReturn(Optional.of(oldSession));
        when(userAccountPort.findById(user.id())).thenReturn(Optional.of(user));
        mockTokenIssuance("jwt-rotated", "raw-new-refresh", "new-hash");

        AuthSessionResult rotated = refreshUseCase.execute(new RefreshSessionCommand("raw-old-refresh-token", "Chrome"));

        assertThat(rotated.accessToken()).isEqualTo("jwt-rotated");
        assertThat(rotated.refreshToken()).isEqualTo("raw-new-refresh");

        RefreshTokenSession reusedSession = oldSession.revoke(FIXED_NOW.minusSeconds(60), UUID.randomUUID());
        when(refreshTokenPort.findByTokenHash("old-hash")).thenReturn(Optional.of(reusedSession));

        assertThatThrownBy(() -> refreshUseCase.execute(new RefreshSessionCommand("raw-old-refresh-token", "Chrome")))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.INVALID_REFRESH_TOKEN));
        verify(refreshTokenPort).revokeAllActiveByUserId(user.id(), FIXED_NOW);
    }

    @Test
    void logoutAndLogoutAll_shouldRevokeSessions() {
        RefreshTokenSession session = new RefreshTokenSession(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "logout-hash",
                FIXED_NOW.plus(Duration.ofDays(1)),
                null,
                null,
                null,
                FIXED_NOW.minusSeconds(30)
        );
        when(refreshTokenGeneratorPort.hashRawToken("raw-logout-token")).thenReturn("logout-hash");
        when(refreshTokenPort.findByTokenHash("logout-hash")).thenReturn(Optional.of(session));

        logoutUseCase.execute(new LogoutCommand("raw-logout-token"));

        ArgumentCaptor<RefreshTokenSession> captor = ArgumentCaptor.forClass(RefreshTokenSession.class);
        verify(refreshTokenPort).save(captor.capture());
        assertThat(captor.getValue().revokedAt()).isEqualTo(FIXED_NOW);

        UUID userId = UUID.randomUUID();
        logoutAllUseCase.execute(userId);
        verify(refreshTokenPort).revokeAllActiveByUserId(userId, FIXED_NOW);
    }

    private void mockTokenIssuance(String jwt, String rawRefresh, String refreshHash) {
        when(accessTokenPort.issueAccessToken(any(UserAccount.class), any(Instant.class))).thenReturn(jwt);
        when(accessTokenPort.accessTokenTtlSeconds()).thenReturn(1800L);
        when(refreshTokenGeneratorPort.generate()).thenReturn(new GeneratedRefreshToken(rawRefresh, refreshHash));
        when(refreshTokenGeneratorPort.refreshTokenTtl()).thenReturn(Duration.ofDays(7));
        when(refreshTokenPort.save(any(RefreshTokenSession.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static UserAccount buildAccount(UserStatus status) {
        return new UserAccount(
                UUID.randomUUID(),
                "driver@evroute.vn",
                "$2a$10$hash",
                "Nguyễn Văn A",
                "0912345678",
                UserRole.USER,
                status,
                null,
                FIXED_NOW.minus(Duration.ofDays(3)),
                FIXED_NOW.minus(Duration.ofDays(3))
        );
    }
}

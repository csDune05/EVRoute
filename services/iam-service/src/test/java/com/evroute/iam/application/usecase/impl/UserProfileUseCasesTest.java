package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.ChangePasswordCommand;
import com.evroute.iam.application.dto.UpdateProfileCommand;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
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
class UserProfileUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T11:00:00Z");

    @Mock
    private UserAccountPort userAccountPort;

    @Mock
    private PasswordHasherPort passwordHasherPort;

    @Mock
    private RefreshTokenPort refreshTokenPort;

    private GetCurrentUserProfileUseCaseImpl getProfileUseCase;
    private UpdateCurrentUserProfileUseCaseImpl updateProfileUseCase;
    private ChangePasswordUseCaseImpl changePasswordUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        getProfileUseCase = new GetCurrentUserProfileUseCaseImpl(userAccountPort);
        updateProfileUseCase = new UpdateCurrentUserProfileUseCaseImpl(userAccountPort, clock);
        changePasswordUseCase = new ChangePasswordUseCaseImpl(
                userAccountPort,
                passwordHasherPort,
                refreshTokenPort,
                clock
        );
    }

    @Test
    void getAndUpdateProfile_shouldReturnAndPersistChanges() {
        UserAccount account = buildActiveAccount();
        when(userAccountPort.findById(account.id())).thenReturn(Optional.of(account));
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAccount fetched = getProfileUseCase.execute(account.id());
        assertThat(fetched.email()).isEqualTo("driver@evroute.vn");

        UserAccount updated = updateProfileUseCase.execute(
                new UpdateProfileCommand(account.id(), "Trần Thị B", "0988777666")
        );

        assertThat(updated.fullName()).isEqualTo("Trần Thị B");
        assertThat(updated.phoneNumber()).isEqualTo("0988777666");
        assertThat(updated.updatedAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void changePassword_shouldUpdateHashAndRevokeAllSessions() {
        UserAccount account = buildActiveAccount();
        when(userAccountPort.findById(account.id())).thenReturn(Optional.of(account));
        when(passwordHasherPort.matches("OldPass123", account.passwordHash())).thenReturn(true);
        when(passwordHasherPort.hash("NewStrongPass456")).thenReturn("$2a$10$newHash");
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        changePasswordUseCase.execute(
                new ChangePasswordCommand(account.id(), "OldPass123", "NewStrongPass456")
        );

        verify(userAccountPort).save(account.withPasswordHash("$2a$10$newHash", FIXED_NOW));
        verify(refreshTokenPort).revokeAllActiveByUserId(account.id(), FIXED_NOW);
    }

    @Test
    void changePassword_shouldRejectIncorrectCurrentPassword() {
        UserAccount account = buildActiveAccount();
        when(userAccountPort.findById(account.id())).thenReturn(Optional.of(account));
        when(passwordHasherPort.matches("WrongPass", account.passwordHash())).thenReturn(false);

        assertThatThrownBy(() -> changePasswordUseCase.execute(
                new ChangePasswordCommand(account.id(), "WrongPass", "NewStrongPass456")
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.INVALID_CURRENT_PASSWORD));
    }

    private static UserAccount buildActiveAccount() {
        return new UserAccount(
                UUID.randomUUID(),
                "driver@evroute.vn",
                "$2a$10$oldHash",
                "Nguyễn Văn A",
                "0912345678",
                UserRole.USER,
                UserStatus.ACTIVE,
                null,
                FIXED_NOW.minusSeconds(3600),
                FIXED_NOW.minusSeconds(3600)
        );
    }
}

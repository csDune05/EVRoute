package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.BootstrapAdminCommand;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootstrapAdminAccountUseCaseImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T10:30:00Z");

    @Mock
    private UserAccountPort userAccountPort;

    @Mock
    private PasswordHasherPort passwordHasherPort;

    private BootstrapAdminAccountUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        useCase = new BootstrapAdminAccountUseCaseImpl(userAccountPort, passwordHasherPort, fixedClock);
    }

    @Test
    void execute_shouldCreateAdminWhenNoneExists() {
        when(userAccountPort.existsByRole(UserRole.ADMIN)).thenReturn(false);
        when(userAccountPort.existsByEmail("admin@evroute.vn")).thenReturn(false);
        when(passwordHasherPort.hash("Admin@12345")).thenReturn("$2a$10$encoded");
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<UserAccount> created = useCase.execute(
                new BootstrapAdminCommand("  Admin@EVRoute.VN ", "Admin@12345", "Super Admin")
        );

        assertThat(created).isPresent();
        assertThat(created.get().email()).isEqualTo("admin@evroute.vn");
        assertThat(created.get().role()).isEqualTo(UserRole.ADMIN);
        assertThat(created.get().status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(created.get().passwordHash()).isEqualTo("$2a$10$encoded");
        assertThat(created.get().createdAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void execute_shouldSkipWhenAdminAlreadyExists() {
        when(userAccountPort.existsByRole(UserRole.ADMIN)).thenReturn(true);

        Optional<UserAccount> created = useCase.execute(
                new BootstrapAdminCommand("admin@evroute.vn", "Admin@12345", "Super Admin")
        );

        assertThat(created).isEmpty();
        verify(userAccountPort, never()).save(any());
    }

    @Test
    void execute_shouldSkipWhenEmailOrPasswordBlank() {
        Optional<UserAccount> created = useCase.execute(
                new BootstrapAdminCommand("", "Admin@12345", "Admin")
        );

        assertThat(created).isEmpty();
        verify(userAccountPort, never()).existsByRole(any());
    }

    @Test
    void execute_shouldRejectShortPassword() {
        assertThatThrownBy(() -> useCase.execute(
                new BootstrapAdminCommand("admin@evroute.vn", "12345", "Admin")
        )).isInstanceOf(DomainException.class);
    }
}

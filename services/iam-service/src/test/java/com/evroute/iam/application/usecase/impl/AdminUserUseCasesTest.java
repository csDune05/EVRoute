package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.SearchAdminUsersQuery;
import com.evroute.iam.application.dto.UpdateUserRoleCommand;
import com.evroute.iam.application.dto.UpdateUserStatusCommand;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.common.model.PageMetadata;
import com.evroute.iam.common.model.PageResult;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.AdminUserQueryPort;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T12:00:00Z");

    @Mock
    private AdminUserQueryPort adminUserQueryPort;

    @Mock
    private UserAccountPort userAccountPort;

    @Mock
    private RefreshTokenPort refreshTokenPort;

    private SearchAdminUsersUseCaseImpl searchUseCase;
    private UpdateAdminUserStatusUseCaseImpl updateStatusUseCase;
    private UpdateAdminUserRoleUseCaseImpl updateRoleUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        searchUseCase = new SearchAdminUsersUseCaseImpl(adminUserQueryPort);
        updateStatusUseCase = new UpdateAdminUserStatusUseCaseImpl(userAccountPort, refreshTokenPort, clock);
        updateRoleUseCase = new UpdateAdminUserRoleUseCaseImpl(userAccountPort, clock);
    }

    @Test
    void searchUsers_shouldReturnPagedResult() {
        UserAccount user = buildAccount(UUID.randomUUID(), UserRole.USER, UserStatus.ACTIVE);
        PageResult<UserAccount> page = new PageResult<>(List.of(user), PageMetadata.of(1, 20, 1));
        when(adminUserQueryPort.searchUsers(any())).thenReturn(page);

        PageResult<UserAccount> result = searchUseCase.execute(
                new SearchAdminUsersQuery("driver", UserRole.USER, UserStatus.ACTIVE, 1, 20)
        );

        assertThat(result.items()).hasSize(1);
        assertThat(result.page().totalElements()).isEqualTo(1L);
    }

    @Test
    void updateStatus_shouldLockTargetAndRevokeSessionsButForbidSelfLock() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UserAccount target = buildAccount(targetId, UserRole.USER, UserStatus.ACTIVE);

        when(userAccountPort.findById(targetId)).thenReturn(Optional.of(target));
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAccount locked = updateStatusUseCase.execute(
                new UpdateUserStatusCommand(adminId, targetId, UserStatus.LOCKED)
        );

        assertThat(locked.status()).isEqualTo(UserStatus.LOCKED);
        verify(refreshTokenPort).revokeAllActiveByUserId(targetId, FIXED_NOW);

        assertThatThrownBy(() -> updateStatusUseCase.execute(
                new UpdateUserStatusCommand(adminId, adminId, UserStatus.LOCKED)
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.CANNOT_MODIFY_SELF));
    }

    @Test
    void updateRole_shouldPromoteOtherUserAndForbidSelfDemotion() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UserAccount target = buildAccount(targetId, UserRole.USER, UserStatus.ACTIVE);

        when(userAccountPort.findById(targetId)).thenReturn(Optional.of(target));
        when(userAccountPort.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

        UserAccount promoted = updateRoleUseCase.execute(
                new UpdateUserRoleCommand(adminId, targetId, UserRole.ADMIN)
        );

        assertThat(promoted.role()).isEqualTo(UserRole.ADMIN);

        assertThatThrownBy(() -> updateRoleUseCase.execute(
                new UpdateUserRoleCommand(adminId, adminId, UserRole.USER)
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.CANNOT_MODIFY_SELF));
    }

    private static UserAccount buildAccount(UUID id, UserRole role, UserStatus status) {
        return new UserAccount(
                id,
                "user@evroute.vn",
                "$2a$10$hash",
                "Nguyễn Văn A",
                null,
                role,
                status,
                null,
                FIXED_NOW.minusSeconds(3600),
                FIXED_NOW.minusSeconds(3600)
        );
    }
}

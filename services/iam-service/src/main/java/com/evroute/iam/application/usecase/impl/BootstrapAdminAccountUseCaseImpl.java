package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.BootstrapAdminCommand;
import com.evroute.iam.application.usecase.BootstrapAdminAccountUseCase;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BootstrapAdminAccountUseCaseImpl implements BootstrapAdminAccountUseCase {

    private static final String DEFAULT_ADMIN_NAME = "EVRoute Administrator";

    private final UserAccountPort userAccountPort;
    private final PasswordHasherPort passwordHasherPort;
    private final Clock clock;

    @Override
    @Transactional
    public Optional<UserAccount> execute(BootstrapAdminCommand command) {
        if (command == null || isBlank(command.email()) || isBlank(command.rawPassword())) {
            log.info("Skipping bootstrap admin creation because email or password is not configured.");
            return Optional.empty();
        }

        if (command.rawPassword().length() < IamDefaults.MIN_PASSWORD_LENGTH) {
            throw DomainException.invalidField(
                    "password",
                    "mật khẩu quản trị phải có tối thiểu " + IamDefaults.MIN_PASSWORD_LENGTH + " ký tự"
            );
        }

        if (userAccountPort.existsByRole(UserRole.ADMIN)) {
            log.info("Bootstrap admin skipped because at least one ADMIN account already exists.");
            return Optional.empty();
        }

        String normalizedEmail = UserAccount.normalizeEmail(command.email());
        if (userAccountPort.existsByEmail(normalizedEmail)) {
            log.warn("Bootstrap admin skipped because email '{}' is already registered.", normalizedEmail);
            return Optional.empty();
        }

        String fullName = isBlank(command.fullName()) ? DEFAULT_ADMIN_NAME : command.fullName().trim();
        String passwordHash = passwordHasherPort.hash(command.rawPassword());
        Instant now = Instant.now(clock);

        UserAccount adminAccount = new UserAccount(
                UUID.randomUUID(),
                normalizedEmail,
                passwordHash,
                fullName,
                null,
                UserRole.ADMIN,
                UserStatus.ACTIVE,
                null,
                now,
                now
        );

        UserAccount saved = userAccountPort.save(adminAccount);
        log.info("Created initial ADMIN account with email '{}'.", saved.email());

        return Optional.of(saved);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

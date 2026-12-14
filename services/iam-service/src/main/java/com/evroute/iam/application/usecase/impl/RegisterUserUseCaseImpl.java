package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.RegisterCommand;
import com.evroute.iam.application.usecase.RegisterUserUseCase;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegisterUserUseCaseImpl implements RegisterUserUseCase {

    private final UserAccountPort userAccountPort;
    private final PasswordHasherPort passwordHasherPort;
    private final SessionTokenSupport sessionTokenSupport;
    private final Clock clock;

    @Override
    @Transactional
    public AuthSessionResult execute(RegisterCommand command) {
        validatePassword(command.rawPassword());
        String normalizedEmail = UserAccount.normalizeEmail(command.email());

        if (userAccountPort.existsByEmail(normalizedEmail)) {
            throw new DomainException(IamErrorCode.EMAIL_ALREADY_EXISTS);
        }

        Instant now = Instant.now(clock);
        String passwordHash = passwordHasherPort.hash(command.rawPassword());

        UserAccount newAccount = new UserAccount(
                UUID.randomUUID(),
                normalizedEmail,
                passwordHash,
                command.fullName(),
                command.phoneNumber(),
                UserRole.USER,
                UserStatus.ACTIVE,
                now,
                now,
                now
        );

        UserAccount savedAccount = userAccountPort.save(newAccount);

        return sessionTokenSupport.issueSession(savedAccount, command.userAgent(), now).result();
    }

    private static void validatePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < IamDefaults.MIN_PASSWORD_LENGTH) {
            throw DomainException.invalidField(
                    "password",
                    "mật khẩu phải có tối thiểu " + IamDefaults.MIN_PASSWORD_LENGTH + " ký tự"
            );
        }
        if (rawPassword.length() > IamDefaults.MAX_PASSWORD_LENGTH) {
            throw DomainException.invalidField(
                    "password",
                    "mật khẩu không được vượt quá " + IamDefaults.MAX_PASSWORD_LENGTH + " ký tự"
            );
        }
    }
}

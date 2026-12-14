package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.ChangePasswordCommand;
import com.evroute.iam.application.usecase.ChangePasswordUseCase;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ChangePasswordUseCaseImpl implements ChangePasswordUseCase {

    private final UserAccountPort userAccountPort;
    private final PasswordHasherPort passwordHasherPort;
    private final RefreshTokenPort refreshTokenPort;
    private final Clock clock;

    @Override
    @Transactional
    public void execute(ChangePasswordCommand command) {
        validateNewPassword(command.newPassword());

        UserAccount account = userAccountPort.findById(command.userId())
                .orElseThrow(() -> new DomainException(IamErrorCode.USER_NOT_FOUND));

        if (!account.isActive()) {
            throw new DomainException(IamErrorCode.ACCOUNT_LOCKED);
        }

        if (!passwordHasherPort.matches(command.currentPassword(), account.passwordHash())) {
            throw new DomainException(IamErrorCode.INVALID_CURRENT_PASSWORD);
        }

        Instant now = Instant.now(clock);
        String newHash = passwordHasherPort.hash(command.newPassword());
        userAccountPort.save(account.withPasswordHash(newHash, now));
        refreshTokenPort.revokeAllActiveByUserId(account.id(), now);
    }

    private static void validateNewPassword(String newPassword) {
        if (newPassword == null || newPassword.length() < IamDefaults.MIN_PASSWORD_LENGTH) {
            throw DomainException.invalidField(
                    "newPassword",
                    "mật khẩu mới phải có tối thiểu " + IamDefaults.MIN_PASSWORD_LENGTH + " ký tự"
            );
        }
        if (newPassword.length() > IamDefaults.MAX_PASSWORD_LENGTH) {
            throw DomainException.invalidField(
                    "newPassword",
                    "mật khẩu mới không được vượt quá " + IamDefaults.MAX_PASSWORD_LENGTH + " ký tự"
            );
        }
    }
}

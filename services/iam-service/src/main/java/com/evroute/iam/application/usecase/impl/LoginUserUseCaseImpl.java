package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.LoginCommand;
import com.evroute.iam.application.usecase.LoginUserUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.PasswordHasherPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LoginUserUseCaseImpl implements LoginUserUseCase {

    private final UserAccountPort userAccountPort;
    private final PasswordHasherPort passwordHasherPort;
    private final SessionTokenSupport sessionTokenSupport;
    private final Clock clock;

    @Override
    @Transactional
    public AuthSessionResult execute(LoginCommand command) {
        String normalizedEmail = UserAccount.normalizeEmail(command.email());
        UserAccount account = userAccountPort.findByEmail(normalizedEmail)
                .orElseThrow(() -> new DomainException(IamErrorCode.INVALID_CREDENTIALS));

        if (!passwordHasherPort.matches(command.rawPassword(), account.passwordHash())) {
            throw new DomainException(IamErrorCode.INVALID_CREDENTIALS);
        }

        if (!account.isActive()) {
            throw new DomainException(IamErrorCode.ACCOUNT_LOCKED);
        }

        Instant now = Instant.now(clock);
        UserAccount updatedAccount = userAccountPort.save(account.withLastLogin(now));

        return sessionTokenSupport.issueSession(updatedAccount, command.userAgent(), now).result();
    }
}

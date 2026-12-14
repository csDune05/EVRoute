package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.UpdateProfileCommand;
import com.evroute.iam.application.usecase.UpdateCurrentUserProfileUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UpdateCurrentUserProfileUseCaseImpl implements UpdateCurrentUserProfileUseCase {

    private final UserAccountPort userAccountPort;
    private final Clock clock;

    @Override
    @Transactional
    public UserAccount execute(UpdateProfileCommand command) {
        UserAccount account = userAccountPort.findById(command.userId())
                .orElseThrow(() -> new DomainException(IamErrorCode.USER_NOT_FOUND));

        if (!account.isActive()) {
            throw new DomainException(IamErrorCode.ACCOUNT_LOCKED);
        }

        UserAccount updated = account.withProfileUpdated(
                command.fullName(),
                command.phoneNumber(),
                Instant.now(clock)
        );

        return userAccountPort.save(updated);
    }
}

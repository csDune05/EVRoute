package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.UpdateUserStatusCommand;
import com.evroute.iam.application.usecase.UpdateAdminUserStatusUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.RefreshTokenPort;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UpdateAdminUserStatusUseCaseImpl implements UpdateAdminUserStatusUseCase {

    private final UserAccountPort userAccountPort;
    private final RefreshTokenPort refreshTokenPort;
    private final Clock clock;

    @Override
    @Transactional
    public UserAccount execute(UpdateUserStatusCommand command) {
        if (command.actorUserId().equals(command.targetUserId()) && command.status() == UserStatus.LOCKED) {
            throw new DomainException(IamErrorCode.CANNOT_MODIFY_SELF);
        }

        UserAccount target = userAccountPort.findById(command.targetUserId())
                .orElseThrow(() -> new DomainException(IamErrorCode.USER_NOT_FOUND));

        Instant now = Instant.now(clock);
        UserAccount updated = userAccountPort.save(target.withStatus(command.status(), now));

        if (command.status() == UserStatus.LOCKED) {
            refreshTokenPort.revokeAllActiveByUserId(target.id(), now);
        }

        return updated;
    }
}

package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.UpdateUserRoleCommand;
import com.evroute.iam.application.usecase.UpdateAdminUserRoleUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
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
public class UpdateAdminUserRoleUseCaseImpl implements UpdateAdminUserRoleUseCase {

    private final UserAccountPort userAccountPort;
    private final Clock clock;

    @Override
    @Transactional
    public UserAccount execute(UpdateUserRoleCommand command) {
        if (command.actorUserId().equals(command.targetUserId()) && command.role() != UserRole.ADMIN) {
            throw new DomainException(IamErrorCode.CANNOT_MODIFY_SELF);
        }

        UserAccount target = userAccountPort.findById(command.targetUserId())
                .orElseThrow(() -> new DomainException(IamErrorCode.USER_NOT_FOUND));

        UserAccount updated = target.withRole(command.role(), Instant.now(clock));

        return userAccountPort.save(updated);
    }
}

package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.GetCurrentUserProfileUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.UserAccountPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetCurrentUserProfileUseCaseImpl implements GetCurrentUserProfileUseCase {

    private final UserAccountPort userAccountPort;

    @Override
    @Transactional(readOnly = true)
    public UserAccount execute(UUID userId) {
        UserAccount account = userAccountPort.findById(userId)
                .orElseThrow(() -> new DomainException(IamErrorCode.USER_NOT_FOUND));

        if (!account.isActive()) {
            throw new DomainException(IamErrorCode.ACCOUNT_LOCKED);
        }

        return account;
    }
}

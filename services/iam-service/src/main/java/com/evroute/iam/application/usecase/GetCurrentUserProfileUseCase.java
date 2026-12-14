package com.evroute.iam.application.usecase;

import com.evroute.iam.domain.model.entity.UserAccount;

import java.util.UUID;

public interface GetCurrentUserProfileUseCase {

    UserAccount execute(UUID userId);
}

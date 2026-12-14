package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.UpdateProfileCommand;
import com.evroute.iam.domain.model.entity.UserAccount;

public interface UpdateCurrentUserProfileUseCase {

    UserAccount execute(UpdateProfileCommand command);
}

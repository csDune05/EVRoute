package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.UpdateUserStatusCommand;
import com.evroute.iam.domain.model.entity.UserAccount;

public interface UpdateAdminUserStatusUseCase {

    UserAccount execute(UpdateUserStatusCommand command);
}

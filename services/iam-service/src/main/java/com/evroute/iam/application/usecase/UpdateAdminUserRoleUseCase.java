package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.UpdateUserRoleCommand;
import com.evroute.iam.domain.model.entity.UserAccount;

public interface UpdateAdminUserRoleUseCase {

    UserAccount execute(UpdateUserRoleCommand command);
}

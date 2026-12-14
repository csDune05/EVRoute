package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.BootstrapAdminCommand;
import com.evroute.iam.domain.model.entity.UserAccount;

import java.util.Optional;

public interface BootstrapAdminAccountUseCase {

    Optional<UserAccount> execute(BootstrapAdminCommand command);
}

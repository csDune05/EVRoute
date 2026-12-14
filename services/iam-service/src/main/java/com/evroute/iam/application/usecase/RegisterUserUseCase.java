package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.RegisterCommand;

public interface RegisterUserUseCase {

    AuthSessionResult execute(RegisterCommand command);
}

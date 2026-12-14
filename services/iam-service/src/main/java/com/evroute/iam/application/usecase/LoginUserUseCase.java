package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.LoginCommand;

public interface LoginUserUseCase {

    AuthSessionResult execute(LoginCommand command);
}

package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.AuthSessionResult;
import com.evroute.iam.application.dto.RefreshSessionCommand;

public interface RefreshTokenUseCase {

    AuthSessionResult execute(RefreshSessionCommand command);
}

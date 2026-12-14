package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.LogoutCommand;

public interface LogoutUseCase {

    void execute(LogoutCommand command);
}

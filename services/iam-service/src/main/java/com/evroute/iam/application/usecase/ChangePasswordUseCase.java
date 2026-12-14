package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.ChangePasswordCommand;

public interface ChangePasswordUseCase {

    void execute(ChangePasswordCommand command);
}

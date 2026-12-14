package com.evroute.iam.application.usecase;

import java.util.UUID;

public interface LogoutAllSessionsUseCase {

    void execute(UUID userId);
}

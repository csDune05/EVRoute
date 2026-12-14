package com.evroute.iam.infrastructure.config;

import com.evroute.iam.application.dto.BootstrapAdminCommand;
import com.evroute.iam.application.usecase.BootstrapAdminAccountUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final IamProperties properties;
    private final BootstrapAdminAccountUseCase bootstrapAdminAccountUseCase;

    @Override
    public void run(ApplicationArguments args) {
        IamProperties.BootstrapAdminProperties config = properties.bootstrapAdmin();
        if (!config.enabled()) {
            return;
        }

        bootstrapAdminAccountUseCase.execute(new BootstrapAdminCommand(
                config.email(),
                config.password(),
                config.fullName()
        ));
    }
}

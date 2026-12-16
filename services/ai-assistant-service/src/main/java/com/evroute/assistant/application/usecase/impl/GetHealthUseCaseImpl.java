package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.usecase.GetHealthUseCase;
import com.evroute.assistant.common.constants.AssistantDefaults;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.model.HealthStatus;
import com.evroute.assistant.domain.port.out.DatabaseHealthPort;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetHealthUseCaseImpl implements GetHealthUseCase {

    private final DatabaseHealthPort databaseHealthPort;
    private final LlmGatewayPort llmGatewayPort;
    private final Clock clock;

    @Override
    public HealthStatus execute() {
        if (!databaseHealthPort.isDatabaseReachable()) {
            throw new DomainException(
                    CommonErrorCode.SERVICE_UNAVAILABLE,
                    "Cơ sở dữ liệu evroute_assistant hiện không khả dụng."
            );
        }

        return new HealthStatus(
                AssistantDefaults.HEALTH_STATUS_OK,
                AssistantDefaults.SERVICE_NAME,
                llmGatewayPort.configuredProviders(),
                Instant.now(clock)
        );
    }
}

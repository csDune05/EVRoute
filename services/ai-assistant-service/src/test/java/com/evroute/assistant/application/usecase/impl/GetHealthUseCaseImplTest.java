package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.model.HealthStatus;
import com.evroute.assistant.domain.port.out.DatabaseHealthPort;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetHealthUseCaseImplTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-16T08:00:00Z");

    @Mock
    private DatabaseHealthPort databaseHealthPort;

    @Mock
    private LlmGatewayPort llmGatewayPort;

    private GetHealthUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        useCase = new GetHealthUseCaseImpl(databaseHealthPort, llmGatewayPort, fixedClock);
    }

    @Test
    void execute_shouldReturnOkStatusAndConfiguredProvidersWhenDatabaseIsReachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(true);
        when(llmGatewayPort.configuredProviders()).thenReturn(List.of(LlmProviderType.GEMINI, LlmProviderType.GROQ));

        HealthStatus result = useCase.execute();

        assertThat(result.status()).isEqualTo("ok");
        assertThat(result.service()).isEqualTo("ai-assistant-service");
        assertThat(result.configuredProviders()).containsExactly(LlmProviderType.GEMINI, LlmProviderType.GROQ);
        assertThat(result.timestamp()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void execute_shouldThrowServiceUnavailableWhenDatabaseIsUnreachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute())
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(CommonErrorCode.SERVICE_UNAVAILABLE);
                });
    }
}

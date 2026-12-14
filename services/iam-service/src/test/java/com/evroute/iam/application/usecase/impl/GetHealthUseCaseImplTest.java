package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.HealthStatusResult;
import com.evroute.iam.common.error.CommonErrorCode;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.port.out.DatabaseHealthPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetHealthUseCaseImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T10:30:00Z");

    @Mock
    private DatabaseHealthPort databaseHealthPort;

    private GetHealthUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        useCase = new GetHealthUseCaseImpl(databaseHealthPort, fixedClock);
    }

    @Test
    void execute_shouldReturnOkWhenDatabaseReachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(true);

        HealthStatusResult result = useCase.execute();

        assertThat(result.status()).isEqualTo("ok");
        assertThat(result.service()).isEqualTo("iam-service");
        assertThat(result.timestamp()).isEqualTo(FIXED_NOW);
    }

    @Test
    void execute_shouldThrowServiceUnavailableWhenDatabaseDown() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute())
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.SERVICE_UNAVAILABLE));
    }
}

package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.HealthStatusResult;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.port.out.DatabaseHealthPort;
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

    private static final Instant FIXED_TIME = Instant.parse("2026-12-01T10:15:30Z");

    @Mock
    private DatabaseHealthPort databaseHealthPort;

    private GetHealthUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_TIME, ZoneOffset.UTC);
        useCase = new GetHealthUseCaseImpl(databaseHealthPort, fixedClock);
    }

    @Test
    void execute_shouldReturnOkStatusWithFixedTimestamp_whenDatabaseIsReachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(true);

        HealthStatusResult result = useCase.execute();

        assertThat(result.status()).isEqualTo("ok");
        assertThat(result.service()).isEqualTo("charging-infrastructure-service");
        assertThat(result.timestamp()).isEqualTo(FIXED_TIME);
    }

    @Test
    void execute_shouldThrowServiceUnavailable_whenDatabaseIsUnreachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute())
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode().code()).isEqualTo("SERVICE_UNAVAILABLE");
                    assertThat(domainEx.errorCode().httpStatus()).isEqualTo(503);
                });
    }
}

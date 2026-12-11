package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.HealthStatusResult;
import com.evroute.routing.common.error.CommonErrorCode;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.port.out.DatabaseHealthPort;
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

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-11T10:15:30Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    @Mock
    private DatabaseHealthPort databaseHealthPort;

    @Test
    void execute_shouldReturnOkStatus_whenDatabaseIsReachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(true);
        GetHealthUseCaseImpl useCase = new GetHealthUseCaseImpl(databaseHealthPort, FIXED_CLOCK);

        HealthStatusResult result = useCase.execute();

        assertThat(result.status()).isEqualTo("ok");
        assertThat(result.service()).isEqualTo("routing-service");
        assertThat(result.timestamp()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void execute_shouldThrowServiceUnavailable_whenDatabaseIsUnreachable() {
        when(databaseHealthPort.isDatabaseReachable()).thenReturn(false);
        GetHealthUseCaseImpl useCase = new GetHealthUseCaseImpl(databaseHealthPort, FIXED_CLOCK);

        assertThatThrownBy(useCase::execute)
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.SERVICE_UNAVAILABLE);
    }
}

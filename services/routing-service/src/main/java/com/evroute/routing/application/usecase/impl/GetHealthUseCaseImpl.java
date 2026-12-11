package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.HealthStatusResult;
import com.evroute.routing.application.usecase.GetHealthUseCase;
import com.evroute.routing.common.error.CommonErrorCode;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.port.out.DatabaseHealthPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetHealthUseCaseImpl implements GetHealthUseCase {

    public static final String SERVICE_NAME = "routing-service";
    public static final String STATUS_OK = "ok";

    private final DatabaseHealthPort databaseHealthPort;
    private final Clock clock;

    @Override
    public HealthStatusResult execute() {
        if (!databaseHealthPort.isDatabaseReachable()) {
            throw new DomainException(
                    CommonErrorCode.SERVICE_UNAVAILABLE,
                    "Cơ sở dữ liệu đồ thị định tuyến tạm thời không khả dụng."
            );
        }

        return new HealthStatusResult(STATUS_OK, SERVICE_NAME, Instant.now(clock));
    }
}

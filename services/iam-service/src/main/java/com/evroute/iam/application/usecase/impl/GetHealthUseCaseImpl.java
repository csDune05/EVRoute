package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.HealthStatusResult;
import com.evroute.iam.application.usecase.GetHealthUseCase;
import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.CommonErrorCode;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.port.out.DatabaseHealthPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetHealthUseCaseImpl implements GetHealthUseCase {

    private static final String STATUS_OK = "ok";

    private final DatabaseHealthPort databaseHealthPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public HealthStatusResult execute() {
        if (!databaseHealthPort.isDatabaseReachable()) {
            throw new DomainException(
                    CommonErrorCode.SERVICE_UNAVAILABLE,
                    "Cơ sở dữ liệu định danh (evroute_iam) hiện không khả dụng."
            );
        }

        return new HealthStatusResult(STATUS_OK, IamDefaults.SERVICE_NAME, Instant.now(clock));
    }
}

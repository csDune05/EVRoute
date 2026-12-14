package com.evroute.iam.presentation.rest.mapper;

import com.evroute.iam.application.dto.HealthStatusResult;
import com.evroute.iam.presentation.rest.dto.response.HealthResponse;
import org.springframework.stereotype.Component;

@Component
public class IamReferenceRestMapper {

    public HealthResponse toHealthResponse(HealthStatusResult result) {
        return new HealthResponse(result.status(), result.service(), result.timestamp());
    }
}

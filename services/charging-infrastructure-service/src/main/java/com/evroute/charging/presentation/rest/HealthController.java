package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.usecase.GetHealthUseCase;
import com.evroute.charging.presentation.rest.dto.HealthResponse;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HealthController {

    private final GetHealthUseCase getHealthUseCase;
    private final ReferenceDataRestMapper mapper;

    @GetMapping({"/api/v1/health", "/health"})
    public HealthResponse getHealth() {
        return mapper.toHealthResponse(getHealthUseCase.execute());
    }
}

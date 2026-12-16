package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.application.usecase.GetHealthUseCase;
import com.evroute.assistant.presentation.rest.dto.response.HealthResponse;
import com.evroute.assistant.presentation.rest.mapper.AssistantRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class HealthController {

    private final GetHealthUseCase getHealthUseCase;
    private final AssistantRestMapper mapper;

    @GetMapping({"/api/v1/health", "/health"})
    public ResponseEntity<HealthResponse> health() {
        return ResponseEntity.ok(mapper.toHealthResponse(getHealthUseCase.execute()));
    }
}

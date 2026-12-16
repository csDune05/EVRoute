package com.evroute.assistant.presentation.rest.dto.response;

import java.time.Instant;
import java.util.List;

public record HealthResponse(
        String status,
        String service,
        List<String> configuredProviders,
        Instant timestamp
) {

    public HealthResponse {
        configuredProviders = configuredProviders == null ? List.of() : List.copyOf(configuredProviders);
    }
}

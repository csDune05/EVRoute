package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.LlmProviderType;

import java.time.Instant;
import java.util.List;

public record HealthStatus(
        String status,
        String service,
        List<LlmProviderType> configuredProviders,
        Instant timestamp
) {

    public HealthStatus {
        configuredProviders = configuredProviders == null ? List.of() : List.copyOf(configuredProviders);
    }
}

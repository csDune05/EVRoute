package com.evroute.charging.application.dto;

import java.time.Instant;
import java.util.Objects;

public record HealthStatusResult(
        String status,
        String service,
        Instant timestamp
) {

    public HealthStatusResult {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(service, "service must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }
}

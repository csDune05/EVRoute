package com.evroute.routing.application.dto;

import java.time.Instant;

public record HealthStatusResult(String status, String service, Instant timestamp) {
}

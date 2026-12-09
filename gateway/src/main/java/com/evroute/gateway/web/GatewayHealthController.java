package com.evroute.gateway.web;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;

@RestController
@RequiredArgsConstructor
public class GatewayHealthController {

    private static final String STATUS_OK = "ok";
    private static final String SERVICE_NAME = "gateway";

    private final Clock clock;

    @GetMapping({"/api/v1/health", "/health"})
    public HealthResponse getHealth() {
        return new HealthResponse(STATUS_OK, SERVICE_NAME, Instant.now(clock));
    }

    public record HealthResponse(
            String status,
            String service,
            Instant timestamp
    ) {
    }
}

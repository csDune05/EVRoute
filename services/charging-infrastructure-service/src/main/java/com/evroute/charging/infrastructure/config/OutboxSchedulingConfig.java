package com.evroute.charging.infrastructure.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(
        prefix = "evroute.charging.outbox",
        name = "relay-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class OutboxSchedulingConfig {
}

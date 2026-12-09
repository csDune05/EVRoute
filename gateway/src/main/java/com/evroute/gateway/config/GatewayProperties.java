package com.evroute.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "evroute.gateway")
public record GatewayProperties(CorsProperties cors) {

    public GatewayProperties {
        cors = cors == null
                ? new CorsProperties(List.of(), List.of(), List.of(), List.of(), false, Duration.ofHours(1))
                : cors;
    }

    public record CorsProperties(
            List<String> allowedOrigins,
            List<String> allowedMethods,
            List<String> allowedHeaders,
            List<String> exposedHeaders,
            boolean allowCredentials,
            Duration maxAge
    ) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
            allowedMethods = allowedMethods == null ? List.of() : List.copyOf(allowedMethods);
            allowedHeaders = allowedHeaders == null ? List.of() : List.copyOf(allowedHeaders);
            exposedHeaders = exposedHeaders == null ? List.of() : List.copyOf(exposedHeaders);
            maxAge = maxAge == null ? Duration.ofHours(1) : maxAge;
        }
    }
}

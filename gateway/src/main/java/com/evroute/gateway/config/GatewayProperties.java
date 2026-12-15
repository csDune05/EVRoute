package com.evroute.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "evroute.gateway")
public record GatewayProperties(CorsProperties cors, JwtProperties jwt) {

    public GatewayProperties {
        cors = cors == null
                ? new CorsProperties(List.of(), List.of(), List.of(), List.of(), false, Duration.ofHours(1))
                : cors;
        jwt = jwt == null ? new JwtProperties("", "evroute-iam") : jwt;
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

    public record JwtProperties(String secret, String issuer) {

        public JwtProperties {
            secret = secret == null ? "" : secret;
            issuer = (issuer == null || issuer.isBlank()) ? "evroute-iam" : issuer;
        }
    }
}

package com.evroute.iam.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties(prefix = "evroute.iam")
public record IamProperties(
        JwtProperties jwt,
        BootstrapAdminProperties bootstrapAdmin,
        CorsProperties cors
) {

    public IamProperties {
        jwt = jwt == null
                ? new JwtProperties("", "evroute-iam", Duration.ofMinutes(30), Duration.ofDays(7))
                : jwt;
        bootstrapAdmin = bootstrapAdmin == null
                ? new BootstrapAdminProperties(false, "", "", "EVRoute Administrator")
                : bootstrapAdmin;
        cors = cors == null ? new CorsProperties(List.of()) : cors;
    }

    public record JwtProperties(
            String secret,
            String issuer,
            Duration accessTokenTtl,
            Duration refreshTokenTtl
    ) {

        public JwtProperties {
            issuer = (issuer == null || issuer.isBlank()) ? "evroute-iam" : issuer;
            accessTokenTtl = accessTokenTtl == null ? Duration.ofMinutes(30) : accessTokenTtl;
            refreshTokenTtl = refreshTokenTtl == null ? Duration.ofDays(7) : refreshTokenTtl;
        }
    }

    public record BootstrapAdminProperties(
            boolean enabled,
            String email,
            String password,
            String fullName
    ) {
    }

    public record CorsProperties(List<String> allowedOrigins) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }
}

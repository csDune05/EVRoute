package com.evroute.iam.infrastructure.config;

import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.common.constants.TraceConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableConfigurationProperties(IamProperties.class)
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private static final long MAX_AGE_SECONDS = 3600L;

    private final IamProperties properties;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> origins = properties.cors().allowedOrigins();
        if (origins.isEmpty()) {
            return;
        }

        registry.addMapping("/api/**")
                .allowedOrigins(origins.toArray(String[]::new))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders(
                        "Content-Type",
                        "Accept",
                        IdentityHeaderConstants.AUTHORIZATION_HEADER,
                        TraceConstants.TRACE_ID_HEADER
                )
                .exposedHeaders(TraceConstants.TRACE_ID_HEADER)
                .maxAge(MAX_AGE_SECONDS);
    }
}

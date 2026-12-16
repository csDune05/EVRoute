package com.evroute.assistant.infrastructure.config;

import com.evroute.assistant.common.constants.TraceConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(AssistantProperties.class)
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer {

    private static final long MAX_AGE_SECONDS = 3600L;

    private final AssistantProperties properties;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = properties.cors().allowedOrigins().toArray(String[]::new);
        if (origins.length == 0) {
            return;
        }

        registry.addMapping("/api/**")
                .allowedOrigins(origins)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Accept", "Authorization", TraceConstants.TRACE_ID_HEADER)
                .exposedHeaders(TraceConstants.TRACE_ID_HEADER)
                .maxAge(MAX_AGE_SECONDS);
    }
}

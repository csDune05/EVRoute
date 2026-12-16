package com.evroute.assistant.infrastructure.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "evroute.assistant")
public record AssistantProperties(
        @Min(1) int maxToolIterations,
        @Min(1) int maxHistoryMessages,
        @Valid RateLimitProperties rateLimit,
        @Valid CorsProperties cors,
        @Valid UpstreamProperties upstream,
        @Valid LlmProperties llm
) {

    public AssistantProperties {
        rateLimit = rateLimit == null ? new RateLimitProperties(15, 50) : rateLimit;
        cors = cors == null ? new CorsProperties(List.of()) : cors;
        upstream = upstream == null
                ? new UpstreamProperties(
                        "http://localhost:5001",
                        "http://localhost:5002",
                        "http://localhost:5003",
                        Duration.ofSeconds(3),
                        Duration.ofSeconds(12)
                )
                : upstream;
        llm = llm == null
                ? new LlmProperties(
                        "gemini",
                        "gemini,groq",
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(25),
                        0.2,
                        1024,
                        new ProviderConfig("https://generativelanguage.googleapis.com", "", "gemini-3.5-flash-lite"),
                        new ProviderConfig("https://api.groq.com/openai/v1", "", "openai/gpt-oss-120b"),
                        new ProviderConfig("https://openrouter.ai/api/v1", "", "google/gemini-2.0-flash-exp:free")
                )
                : llm;
    }

    public record RateLimitProperties(
            @Min(1) int guestRequestsPerHour,
            @Min(1) int userRequestsPerHour
    ) {
    }

    public record CorsProperties(List<String> allowedOrigins) {

        public CorsProperties {
            allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
        }
    }

    public record UpstreamProperties(
            @NotBlank String chargingServiceUrl,
            @NotBlank String routingServiceUrl,
            @NotBlank String iamServiceUrl,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout
    ) {
    }

    public record LlmProperties(
            @NotBlank String primaryProvider,
            @NotBlank String fallbackOrder,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout,
            @DecimalMin("0.0") @DecimalMax("2.0") double temperature,
            @Min(64) int maxOutputTokens,
            @Valid ProviderConfig gemini,
            @Valid ProviderConfig groq,
            @Valid ProviderConfig openrouter
    ) {
    }

    public record ProviderConfig(
            @NotBlank String baseUrl,
            String apiKey,
            @NotBlank String model
    ) {

        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }

        public String normalizedBaseUrl() {
            return baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        }
    }
}

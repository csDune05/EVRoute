package com.evroute.assistant.domain.enums;

import java.util.Locale;
import java.util.Optional;

public enum LlmProviderType {
    GEMINI,
    GROQ,
    OPENROUTER;

    public static Optional<LlmProviderType> fromConfigName(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (LlmProviderType value : values()) {
            if (value.name().equals(normalized)) {
                return Optional.of(value);
            }
        }

        return Optional.empty();
    }
}

package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;

public class LlmProviderException extends RuntimeException {

    private final LlmProviderType provider;
    private final int statusCode;

    public LlmProviderException(LlmProviderType provider, int statusCode, String message) {
        super(message);
        this.provider = provider;
        this.statusCode = statusCode;
    }

    public LlmProviderException(LlmProviderType provider, int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.statusCode = statusCode;
    }

    public LlmProviderType provider() {
        return provider;
    }

    public int statusCode() {
        return statusCode;
    }
}

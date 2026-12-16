package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;

public interface LlmProviderClient {

    LlmProviderType providerType();

    boolean isConfigured();

    LlmChatResponse execute(LlmChatRequest request);
}

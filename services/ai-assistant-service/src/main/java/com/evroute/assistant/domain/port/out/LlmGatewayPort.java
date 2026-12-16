package com.evroute.assistant.domain.port.out;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;

import java.util.List;

public interface LlmGatewayPort {

    LlmChatResponse chat(LlmChatRequest request);

    List<LlmProviderType> configuredProviders();
}

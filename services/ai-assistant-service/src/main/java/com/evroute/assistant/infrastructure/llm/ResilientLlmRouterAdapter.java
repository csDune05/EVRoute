package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class ResilientLlmRouterAdapter implements LlmGatewayPort {

    private final Map<LlmProviderType, LlmProviderClient> clientsByType;
    private final List<LlmProviderType> failoverOrder;

    public ResilientLlmRouterAdapter(
            List<LlmProviderClient> clients,
            AssistantProperties properties
    ) {
        this.clientsByType = new EnumMap<>(LlmProviderType.class);
        for (LlmProviderClient client : clients) {
            this.clientsByType.put(client.providerType(), client);
        }
        this.failoverOrder = resolveFailoverOrder(properties.llm());
    }

    @Override
    public LlmChatResponse chat(LlmChatRequest request) {
        List<LlmProviderClient> activeChain = resolveActiveChain();
        if (activeChain.isEmpty()) {
            throw new DomainException(
                    AssistantErrorCode.LLM_UNAVAILABLE,
                    "Chưa cấu hình API key cho nhà cung cấp AI nào (Gemini / Groq / OpenRouter)."
            );
        }

        LlmProviderException lastFailure = null;
        for (LlmProviderClient client : activeChain) {
            try {
                return client.execute(request);
            } catch (LlmProviderException ex) {
                lastFailure = ex;
                log.warn(
                        "LLM provider {} failed (status={}): {}. Rotating to next fallback provider.",
                        client.providerType(),
                        ex.statusCode(),
                        ex.getMessage()
                );
            }
        }

        log.error(
                "All configured LLM providers failed [order={}]: {}",
                activeChain.stream().map(LlmProviderClient::providerType).toList(),
                lastFailure != null ? lastFailure.getMessage() : "unknown"
        );

        throw new DomainException(AssistantErrorCode.LLM_UNAVAILABLE);
    }

    @Override
    public List<LlmProviderType> configuredProviders() {
        return resolveActiveChain().stream()
                .map(LlmProviderClient::providerType)
                .toList();
    }

    private List<LlmProviderClient> resolveActiveChain() {
        List<LlmProviderClient> active = new ArrayList<>();
        for (LlmProviderType type : failoverOrder) {
            LlmProviderClient client = clientsByType.get(type);
            if (client != null && client.isConfigured()) {
                active.add(client);
            }
        }

        return active;
    }

    private static List<LlmProviderType> resolveFailoverOrder(AssistantProperties.LlmProperties llm) {
        Set<LlmProviderType> ordered = new LinkedHashSet<>();

        LlmProviderType.fromConfigName(llm.primaryProvider()).ifPresent(ordered::add);

        if (llm.fallbackOrder() != null && !llm.fallbackOrder().isBlank()) {
            for (String token : llm.fallbackOrder().split(",")) {
                LlmProviderType.fromConfigName(token).ifPresent(ordered::add);
            }
        }

        for (LlmProviderType fallback : LlmProviderType.values()) {
            ordered.add(fallback);
        }

        return List.copyOf(ordered);
    }
}

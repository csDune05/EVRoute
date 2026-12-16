package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import com.evroute.assistant.infrastructure.config.RestClientConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class LlmClientConfiguration {

    @Bean
    public LlmProviderClient geminiLlmClient(
            @Qualifier(RestClientConfig.LLM_REST_CLIENT) RestClient llmRestClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        return new GeminiLlmClient(llmRestClient, objectMapper, properties.llm());
    }

    @Bean
    public LlmProviderClient groqLlmClient(
            @Qualifier(RestClientConfig.LLM_REST_CLIENT) RestClient llmRestClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        return new OpenAiCompatLlmClient(
                LlmProviderType.GROQ,
                properties.llm().groq(),
                properties.llm(),
                llmRestClient,
                objectMapper
        );
    }

    @Bean
    public LlmProviderClient openRouterLlmClient(
            @Qualifier(RestClientConfig.LLM_REST_CLIENT) RestClient llmRestClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        return new OpenAiCompatLlmClient(
                LlmProviderType.OPENROUTER,
                properties.llm().openrouter(),
                properties.llm(),
                llmRestClient,
                objectMapper
        );
    }
}

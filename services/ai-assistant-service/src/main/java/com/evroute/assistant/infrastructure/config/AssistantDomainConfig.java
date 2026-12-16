package com.evroute.assistant.infrastructure.config;

import com.evroute.assistant.domain.model.AssistantPolicy;
import com.evroute.assistant.domain.port.out.AssistantToolPort;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;
import com.evroute.assistant.domain.service.AssistantAgentOrchestrator;
import com.evroute.assistant.domain.service.AssistantPromptBuilder;
import com.evroute.assistant.domain.service.EvVietnamKnowledgeBase;
import com.evroute.assistant.domain.service.FollowUpSuggester;
import com.evroute.assistant.domain.service.HanoiLandmarkDirectory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssistantDomainConfig {

    @Bean
    public AssistantPolicy assistantPolicy(AssistantProperties properties) {
        return new AssistantPolicy(
                properties.maxHistoryMessages(),
                properties.rateLimit().guestRequestsPerHour(),
                properties.rateLimit().userRequestsPerHour()
        );
    }

    @Bean
    public HanoiLandmarkDirectory hanoiLandmarkDirectory() {
        return new HanoiLandmarkDirectory();
    }

    @Bean
    public EvVietnamKnowledgeBase evVietnamKnowledgeBase() {
        return new EvVietnamKnowledgeBase();
    }

    @Bean
    public AssistantPromptBuilder assistantPromptBuilder(EvVietnamKnowledgeBase knowledgeBase) {
        return new AssistantPromptBuilder(knowledgeBase);
    }

    @Bean
    public FollowUpSuggester followUpSuggester() {
        return new FollowUpSuggester();
    }

    @Bean
    public AssistantAgentOrchestrator assistantAgentOrchestrator(
            LlmGatewayPort llmGatewayPort,
            AssistantToolPort assistantToolPort,
            AssistantPromptBuilder promptBuilder,
            FollowUpSuggester followUpSuggester,
            AssistantProperties properties
    ) {
        return new AssistantAgentOrchestrator(
                llmGatewayPort,
                assistantToolPort,
                promptBuilder,
                followUpSuggester,
                properties.maxToolIterations()
        );
    }
}

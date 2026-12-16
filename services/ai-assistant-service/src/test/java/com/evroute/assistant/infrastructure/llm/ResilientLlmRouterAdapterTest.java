package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResilientLlmRouterAdapterTest {

    private static final LlmChatRequest SAMPLE_REQUEST = new LlmChatRequest(
            "Bạn là EVRoute AI",
            List.of(LlmMessage.user("Tìm trạm sạc gần Cầu Giấy")),
            List.of()
    );

    @Test
    void chat_shouldReturnPrimaryResponseWithoutCallingFallbackWhenPrimarySucceeds() {
        LlmProviderClient gemini = mockClient(LlmProviderType.GEMINI, true);
        LlmProviderClient groq = mockClient(LlmProviderType.GROQ, true);
        LlmChatResponse expected = new LlmChatResponse("Trạm sạc VinFast Cầu Giấy", List.of(), LlmProviderType.GEMINI);
        when(gemini.execute(SAMPLE_REQUEST)).thenReturn(expected);

        ResilientLlmRouterAdapter router = new ResilientLlmRouterAdapter(
                List.of(gemini, groq),
                propertiesWithOrder("gemini", "gemini,groq")
        );

        LlmChatResponse actual = router.chat(SAMPLE_REQUEST);

        assertThat(actual).isEqualTo(expected);
        verify(groq, never()).execute(any());
    }

    @Test
    void chat_shouldFallbackToGroqWhenGeminiReturnsRateLimit() {
        LlmProviderClient gemini = mockClient(LlmProviderType.GEMINI, true);
        LlmProviderClient groq = mockClient(LlmProviderType.GROQ, true);
        when(gemini.execute(SAMPLE_REQUEST))
                .thenThrow(new LlmProviderException(LlmProviderType.GEMINI, 429, "Quota exceeded"));
        LlmChatResponse fallbackResponse = new LlmChatResponse("Phản hồi từ Groq", List.of(), LlmProviderType.GROQ);
        when(groq.execute(SAMPLE_REQUEST)).thenReturn(fallbackResponse);

        ResilientLlmRouterAdapter router = new ResilientLlmRouterAdapter(
                List.of(gemini, groq),
                propertiesWithOrder("gemini", "gemini,groq")
        );

        LlmChatResponse actual = router.chat(SAMPLE_REQUEST);

        assertThat(actual.providerUsed()).isEqualTo(LlmProviderType.GROQ);
        assertThat(actual.textContent()).isEqualTo("Phản hồi từ Groq");
    }

    @Test
    void chat_shouldSkipUnconfiguredProvidersAndReportOnlyConfiguredOnes() {
        LlmProviderClient gemini = mockClient(LlmProviderType.GEMINI, false);
        LlmProviderClient groq = mockClient(LlmProviderType.GROQ, true);
        LlmProviderClient openRouter = mockClient(LlmProviderType.OPENROUTER, false);
        LlmChatResponse groqResponse = new LlmChatResponse("OK", List.of(), LlmProviderType.GROQ);
        when(groq.execute(SAMPLE_REQUEST)).thenReturn(groqResponse);

        ResilientLlmRouterAdapter router = new ResilientLlmRouterAdapter(
                List.of(gemini, groq, openRouter),
                propertiesWithOrder("gemini", "gemini,groq,openrouter")
        );

        assertThat(router.configuredProviders()).containsExactly(LlmProviderType.GROQ);
        assertThat(router.chat(SAMPLE_REQUEST).providerUsed()).isEqualTo(LlmProviderType.GROQ);
        verify(gemini, never()).execute(any());
    }

    @Test
    void chat_shouldThrowLlmUnavailableWhenAllConfiguredProvidersFail() {
        LlmProviderClient gemini = mockClient(LlmProviderType.GEMINI, true);
        LlmProviderClient groq = mockClient(LlmProviderType.GROQ, true);
        when(gemini.execute(SAMPLE_REQUEST))
                .thenThrow(new LlmProviderException(LlmProviderType.GEMINI, 503, "Gemini down"));
        when(groq.execute(SAMPLE_REQUEST))
                .thenThrow(new LlmProviderException(LlmProviderType.GROQ, 429, "Groq rate limited"));

        ResilientLlmRouterAdapter router = new ResilientLlmRouterAdapter(
                List.of(gemini, groq),
                propertiesWithOrder("gemini", "gemini,groq")
        );

        assertThatThrownBy(() -> router.chat(SAMPLE_REQUEST))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(AssistantErrorCode.LLM_UNAVAILABLE);
                });
    }

    @Test
    void chat_shouldThrowLlmUnavailableWhenNoProviderIsConfigured() {
        LlmProviderClient gemini = mockClient(LlmProviderType.GEMINI, false);

        ResilientLlmRouterAdapter router = new ResilientLlmRouterAdapter(
                List.of(gemini),
                propertiesWithOrder("gemini", "gemini,groq")
        );

        assertThat(router.configuredProviders()).isEmpty();
        assertThatThrownBy(() -> router.chat(SAMPLE_REQUEST))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(AssistantErrorCode.LLM_UNAVAILABLE);
                });
    }

    private static LlmProviderClient mockClient(LlmProviderType type, boolean configured) {
        LlmProviderClient client = mock(LlmProviderClient.class);
        when(client.providerType()).thenReturn(type);
        when(client.isConfigured()).thenReturn(configured);
        return client;
    }

    private static AssistantProperties propertiesWithOrder(String primary, String fallbackOrder) {
        AssistantProperties.ProviderConfig emptyConfig = new AssistantProperties.ProviderConfig(
                "https://example.invalid", "", "test-model"
        );
        AssistantProperties.LlmProperties llm = new AssistantProperties.LlmProperties(
                primary,
                fallbackOrder,
                Duration.ofSeconds(5),
                Duration.ofSeconds(25),
                0.2,
                1024,
                emptyConfig,
                emptyConfig,
                emptyConfig
        );

        return new AssistantProperties(4, 12, null, null, null, llm);
    }
}

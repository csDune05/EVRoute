package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiCompatLlmClientTest {

    private OpenAiCompatLlmClient client;

    @BeforeEach
    void setUp() {
        AssistantProperties.ProviderConfig groqConfig = new AssistantProperties.ProviderConfig(
                "https://api.groq.com/openai/v1",
                "test-groq-key",
                "llama-3.3-70b-versatile"
        );
        AssistantProperties.LlmProperties llmProps = new AssistantProperties.LlmProperties(
                "gemini",
                "gemini,groq",
                Duration.ofSeconds(5),
                Duration.ofSeconds(25),
                0.2,
                1024,
                new AssistantProperties.ProviderConfig("https://generativelanguage.googleapis.com", "", "gemini"),
                groqConfig,
                new AssistantProperties.ProviderConfig("https://openrouter.ai/api/v1", "", "free")
        );
        client = new OpenAiCompatLlmClient(
                LlmProviderType.GROQ,
                groqConfig,
                llmProps,
                RestClient.builder().build(),
                new ObjectMapper()
        );
    }

    @Test
    void buildRequestBody_shouldSerializeMessagesToolsAndToolCallResults() {
        LlmToolDefinition routeTool = new LlmToolDefinition(
                "plan_ev_trip",
                "Lập kế hoạch hành trình theo pin",
                Map.of("type", "object", "properties", Map.of("currentSocPct", Map.of("type", "number")))
        );
        LlmToolCall previousCall = new LlmToolCall("call_abc", "plan_ev_trip", Map.of("currentSocPct", 25));
        LlmChatRequest request = new LlmChatRequest(
                "Bạn là EVRoute AI",
                List.of(
                        LlmMessage.user("Đi từ Cầu Giấy tới Nội Bài với 25% pin"),
                        LlmMessage.assistantToolCalls("", List.of(previousCall)),
                        LlmMessage.toolResult("call_abc", "plan_ev_trip", "{\"reachable\":true}")
                ),
                List.of(routeTool)
        );

        Map<String, Object> body = client.buildRequestBody(request);

        assertThat(body.get("model")).isEqualTo("llama-3.3-70b-versatile");
        assertThat(body.get("tool_choice")).isEqualTo("auto");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> messages = (List<Map<String, Object>>) body.get("messages");
        assertThat(messages).hasSize(4);
        assertThat(messages.get(0).get("role")).isEqualTo("system");
        assertThat(messages.get(1).get("role")).isEqualTo("user");
        assertThat(messages.get(2).get("role")).isEqualTo("assistant");
        assertThat(messages.get(3).get("role")).isEqualTo("tool");
    }

    @Test
    void parseResponse_shouldExtractToolCallsFromOpenAiFormat() {
        String rawJson = """
                {
                  "choices": [
                    {
                      "message": {
                        "role": "assistant",
                        "content": null,
                        "tool_calls": [
                          {
                            "id": "call_groq_1",
                            "type": "function",
                            "function": {
                              "name": "search_charging_stations",
                              "arguments": "{\\"q\\":\\"Mỹ Đình\\",\\"minPowerKw\\":60}"
                            }
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        LlmChatResponse response = client.parseResponse(rawJson);

        assertThat(response.providerUsed()).isEqualTo(LlmProviderType.GROQ);
        assertThat(response.textContent()).isEmpty();
        assertThat(response.toolCalls()).hasSize(1);
        assertThat(response.toolCalls().getFirst().id()).isEqualTo("call_groq_1");
        assertThat(response.toolCalls().getFirst().name()).isEqualTo("search_charging_stations");
        assertThat(response.toolCalls().getFirst().arguments())
                .containsEntry("q", "Mỹ Đình")
                .containsEntry("minPowerKw", 60);
    }

    @Test
    void parseResponse_shouldThrowLlmProviderExceptionWhenChoicesMissing() {
        assertThatThrownBy(() -> client.parseResponse("{\"choices\":[]}"))
                .isInstanceOf(LlmProviderException.class)
                .satisfies(ex -> {
                    LlmProviderException providerEx = (LlmProviderException) ex;
                    assertThat(providerEx.provider()).isEqualTo(LlmProviderType.GROQ);
                    assertThat(providerEx.statusCode()).isEqualTo(502);
                });
    }
}

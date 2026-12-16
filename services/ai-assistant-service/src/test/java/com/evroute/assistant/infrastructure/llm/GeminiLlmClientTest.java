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

class GeminiLlmClientTest {

    private GeminiLlmClient client;

    @BeforeEach
    void setUp() {
        AssistantProperties.ProviderConfig geminiConfig = new AssistantProperties.ProviderConfig(
                "https://generativelanguage.googleapis.com",
                "test-gemini-key",
                "gemini-2.5-flash"
        );
        AssistantProperties.LlmProperties llmProps = new AssistantProperties.LlmProperties(
                "gemini",
                "gemini,groq",
                Duration.ofSeconds(5),
                Duration.ofSeconds(25),
                0.2,
                1024,
                geminiConfig,
                new AssistantProperties.ProviderConfig("https://api.groq.com/openai/v1", "", "llama"),
                new AssistantProperties.ProviderConfig("https://openrouter.ai/api/v1", "", "free")
        );
        client = new GeminiLlmClient(RestClient.builder().build(), new ObjectMapper(), llmProps);
    }

    @Test
    void buildRequestBody_shouldIncludeSystemInstructionToolDeclarationsAndToolResponses() {
        LlmToolDefinition searchTool = new LlmToolDefinition(
                "search_charging_stations",
                "Tìm trạm sạc",
                Map.of("type", "object", "properties", Map.of("q", Map.of("type", "string")))
        );
        LlmToolCall previousCall = new LlmToolCall("call-1", "search_charging_stations", Map.of("q", "Cầu Giấy"));
        LlmChatRequest request = new LlmChatRequest(
                "Bạn là EVRoute AI",
                List.of(
                        LlmMessage.user("Tìm trạm sạc ở Cầu Giấy"),
                        LlmMessage.assistantToolCalls("", List.of(previousCall)),
                        LlmMessage.toolResult("call-1", "search_charging_stations", "{\"count\":2}")
                ),
                List.of(searchTool)
        );

        Map<String, Object> body = client.buildRequestBody(request);

        assertThat(body).containsKeys("system_instruction", "contents", "tools", "generationConfig");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contents = (List<Map<String, Object>>) body.get("contents");
        assertThat(contents).hasSize(3);
        assertThat(contents.get(0).get("role")).isEqualTo("user");
        assertThat(contents.get(1).get("role")).isEqualTo("model");
        assertThat(contents.get(2).get("role")).isEqualTo("user");
    }

    @Test
    void parseResponse_shouldExtractTextAndFunctionCalls() {
        String rawJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "role": "model",
                        "parts": [
                          {"text": "Đang tìm trạm sạc gần bạn."},
                          {
                            "functionCall": {
                              "name": "find_best_stations",
                              "args": {"radiusKm": 5, "vehicleType": "CAR"}
                            },
                            "thoughtSignature": "sig-gemini-35"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        LlmChatResponse response = client.parseResponse(rawJson);

        assertThat(response.providerUsed()).isEqualTo(LlmProviderType.GEMINI);
        assertThat(response.textContent()).isEqualTo("Đang tìm trạm sạc gần bạn.");
        assertThat(response.hasToolCalls()).isTrue();
        assertThat(response.toolCalls()).hasSize(1);
        assertThat(response.toolCalls().getFirst().name()).isEqualTo("find_best_stations");
        assertThat(response.toolCalls().getFirst().thoughtSignature()).isEqualTo("sig-gemini-35");
        assertThat(response.toolCalls().getFirst().arguments())
                .containsEntry("radiusKm", 5)
                .containsEntry("vehicleType", "CAR");
    }

    @Test
    void parseResponse_shouldThrowLlmProviderExceptionWhenCandidatesEmpty() {
        assertThatThrownBy(() -> client.parseResponse("{\"candidates\":[]}"))
                .isInstanceOf(LlmProviderException.class)
                .satisfies(ex -> {
                    LlmProviderException providerEx = (LlmProviderException) ex;
                    assertThat(providerEx.provider()).isEqualTo(LlmProviderType.GEMINI);
                    assertThat(providerEx.statusCode()).isEqualTo(502);
                });
    }
}

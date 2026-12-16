package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class OpenAiCompatLlmClient implements LlmProviderClient {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final LlmProviderType providerType;
    private final AssistantProperties.ProviderConfig providerConfig;
    private final AssistantProperties.LlmProperties llmProperties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public OpenAiCompatLlmClient(
            LlmProviderType providerType,
            AssistantProperties.ProviderConfig providerConfig,
            AssistantProperties.LlmProperties llmProperties,
            RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.providerType = providerType;
        this.providerConfig = providerConfig;
        this.llmProperties = llmProperties;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public LlmProviderType providerType() {
        return providerType;
    }

    @Override
    public boolean isConfigured() {
        return providerConfig != null && providerConfig.hasApiKey();
    }

    @Override
    public LlmChatResponse execute(LlmChatRequest request) {
        if (!isConfigured()) {
            throw new LlmProviderException(providerType, 0, providerType + " API key is not configured");
        }

        String url = providerConfig.normalizedBaseUrl() + "/chat/completions";
        Map<String, Object> body = buildRequestBody(request);

        try {
            String rawResponse = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + providerConfig.apiKey())
                    .body(body)
                    .retrieve()
                    .body(String.class);

            return parseResponse(rawResponse);
        } catch (RestClientResponseException ex) {
            throw new LlmProviderException(
                    providerType,
                    ex.getStatusCode().value(),
                    providerType + " API returned HTTP " + ex.getStatusCode().value(),
                    ex
            );
        } catch (LlmProviderException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmProviderException(
                    providerType,
                    503,
                    "Failed to invoke " + providerType + " API: " + ex.getMessage(),
                    ex
            );
        }
    }

    Map<String, Object> buildRequestBody(LlmChatRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", providerConfig.model());
        payload.put("temperature", llmProperties.temperature());
        payload.put("max_tokens", llmProperties.maxOutputTokens());
        payload.put("messages", buildMessages(request));

        if (!request.tools().isEmpty()) {
            List<Map<String, Object>> tools = request.tools().stream()
                    .map(OpenAiCompatLlmClient::toOpenAiTool)
                    .toList();
            payload.put("tools", tools);
            payload.put("tool_choice", "auto");
        }

        return payload;
    }

    LlmChatResponse parseResponse(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new LlmProviderException(providerType, 502, "Empty response from " + providerType);
        }

        JsonNode root = objectMapper.readTree(rawJson);
        JsonNode choices = root.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new LlmProviderException(providerType, 502, providerType + " returned no choices");
        }

        JsonNode message = choices.get(0).path("message");
        String content = message.hasNonNull("content") ? message.get("content").asString("").trim() : "";
        List<LlmToolCall> toolCalls = new ArrayList<>();

        JsonNode rawToolCalls = message.path("tool_calls");
        if (rawToolCalls.isArray()) {
            for (JsonNode callNode : rawToolCalls) {
                String callId = callNode.path("id").asString("call-" + UUID.randomUUID());
                JsonNode fnNode = callNode.path("function");
                String fnName = fnNode.path("name").asString("");
                String rawArgs = fnNode.path("arguments").asString("{}");
                if (!fnName.isBlank()) {
                    toolCalls.add(new LlmToolCall(callId, fnName, parseArgumentsJson(rawArgs)));
                }
            }
        }

        return new LlmChatResponse(content, toolCalls, providerType);
    }

    private List<Map<String, Object>> buildMessages(LlmChatRequest request) {
        List<Map<String, Object>> messages = new ArrayList<>();

        if (request.systemInstruction() != null && !request.systemInstruction().isBlank()) {
            messages.add(Map.of("role", "system", "content", request.systemInstruction()));
        }

        for (LlmMessage msg : request.messages()) {
            if (msg.role() == MessageRole.USER) {
                messages.add(Map.of("role", "user", "content", msg.content() == null ? "" : msg.content()));
            } else if (msg.role() == MessageRole.ASSISTANT) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("role", "assistant");
                entry.put("content", msg.content() == null ? "" : msg.content());
                if (!msg.toolCalls().isEmpty()) {
                    List<Map<String, Object>> serializedCalls = msg.toolCalls().stream()
                            .map(this::toOpenAiToolCall)
                            .toList();
                    entry.put("tool_calls", serializedCalls);
                }
                messages.add(entry);
            } else if (msg.role() == MessageRole.TOOL) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("role", "tool");
                entry.put("tool_call_id", msg.toolCallId() == null ? "tool-call" : msg.toolCallId());
                if (msg.toolName() != null) {
                    entry.put("name", msg.toolName());
                }
                entry.put("content", msg.content() == null ? "{}" : msg.content());
                messages.add(entry);
            }
        }

        return messages;
    }

    private Map<String, Object> toOpenAiToolCall(LlmToolCall call) {
        String argsJson = objectMapper.writeValueAsString(call.arguments());

        return Map.of(
                "id", call.id(),
                "type", "function",
                "function", Map.of(
                        "name", call.name(),
                        "arguments", argsJson
                )
        );
    }

    private Map<String, Object> parseArgumentsJson(String rawArgs) {
        if (rawArgs == null || rawArgs.isBlank()) {
            return Map.of();
        }

        try {
            JsonNode node = objectMapper.readTree(rawArgs);
            if (node.isObject()) {
                return objectMapper.convertValue(node, MAP_TYPE);
            }

            return Map.of();
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private static Map<String, Object> toOpenAiTool(LlmToolDefinition tool) {
        Map<String, Object> fn = new LinkedHashMap<>();
        fn.put("name", tool.name());
        fn.put("description", tool.description());
        fn.put("parameters", tool.parametersSchema().isEmpty()
                ? Map.of("type", "object", "properties", Map.of())
                : tool.parametersSchema());

        return Map.of("type", "function", "function", fn);
    }
}

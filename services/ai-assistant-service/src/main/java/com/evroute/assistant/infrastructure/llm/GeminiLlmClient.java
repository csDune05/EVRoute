package com.evroute.assistant.infrastructure.llm;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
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

public class GeminiLlmClient implements LlmProviderClient {

    private static final String API_KEY_HEADER = "x-goog-api-key";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AssistantProperties.LlmProperties llmProperties;

    public GeminiLlmClient(
            RestClient restClient,
            ObjectMapper objectMapper,
            AssistantProperties.LlmProperties llmProperties
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.llmProperties = llmProperties;
    }

    @Override
    public LlmProviderType providerType() {
        return LlmProviderType.GEMINI;
    }

    @Override
    public boolean isConfigured() {
        return llmProperties.gemini() != null && llmProperties.gemini().hasApiKey();
    }

    @Override
    public LlmChatResponse execute(LlmChatRequest request) {
        AssistantProperties.ProviderConfig config = llmProperties.gemini();
        if (config == null || !config.hasApiKey()) {
            throw new LlmProviderException(LlmProviderType.GEMINI, 0, "Gemini API key is not configured");
        }

        String url = config.normalizedBaseUrl() + "/v1beta/models/" + config.model() + ":generateContent";
        Map<String, Object> body = buildRequestBody(request);

        try {
            String rawResponse = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(API_KEY_HEADER, config.apiKey())
                    .body(body)
                    .retrieve()
                    .body(String.class);

            return parseResponse(rawResponse);
        } catch (RestClientResponseException ex) {
            throw new LlmProviderException(
                    LlmProviderType.GEMINI,
                    ex.getStatusCode().value(),
                    "Gemini API returned HTTP " + ex.getStatusCode().value(),
                    ex
            );
        } catch (LlmProviderException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LlmProviderException(
                    LlmProviderType.GEMINI,
                    503,
                    "Failed to invoke Gemini API: " + ex.getMessage(),
                    ex
            );
        }
    }

    Map<String, Object> buildRequestBody(LlmChatRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();

        if (request.systemInstruction() != null && !request.systemInstruction().isBlank()) {
            payload.put("system_instruction", Map.of(
                    "parts", List.of(Map.of("text", request.systemInstruction()))
            ));
        }

        payload.put("contents", buildContents(request.messages()));

        if (!request.tools().isEmpty()) {
            List<Map<String, Object>> declarations = request.tools().stream()
                    .map(GeminiLlmClient::toFunctionDeclaration)
                    .toList();
            payload.put("tools", List.of(Map.of("function_declarations", declarations)));
        }

        payload.put("generationConfig", Map.of(
                "temperature", llmProperties.temperature(),
                "maxOutputTokens", llmProperties.maxOutputTokens()
        ));

        return payload;
    }

    LlmChatResponse parseResponse(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new LlmProviderException(LlmProviderType.GEMINI, 502, "Empty response from Gemini API");
        }

        JsonNode root = objectMapper.readTree(rawJson);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new LlmProviderException(LlmProviderType.GEMINI, 502, "Gemini returned no candidates");
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        StringBuilder textBuilder = new StringBuilder();
        List<LlmToolCall> toolCalls = new ArrayList<>();

        if (parts.isArray()) {
            for (JsonNode part : parts) {
                if (part.hasNonNull("text")) {
                    if (!textBuilder.isEmpty()) {
                        textBuilder.append('\n');
                    }
                    textBuilder.append(part.get("text").asString());
                } else if (part.hasNonNull("functionCall")) {
                    JsonNode callNode = part.get("functionCall");
                    String name = callNode.path("name").asString("");
                    Map<String, Object> args = readArgsMap(callNode.get("args"));
                    String thoughtSig = part.hasNonNull("thoughtSignature")
                            ? part.get("thoughtSignature").asString(null)
                            : null;
                    if (!name.isBlank()) {
                        toolCalls.add(new LlmToolCall("gemini-" + UUID.randomUUID(), name, args, thoughtSig));
                    }
                }
            }
        }

        return new LlmChatResponse(textBuilder.toString().trim(), toolCalls, LlmProviderType.GEMINI);
    }

    private List<Map<String, Object>> buildContents(List<LlmMessage> messages) {
        List<Map<String, Object>> contents = new ArrayList<>();

        for (LlmMessage msg : messages) {
            if (msg.role() == MessageRole.SYSTEM) {
                continue;
            }

            if (msg.role() == MessageRole.USER) {
                contents.add(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", msg.content() == null ? "" : msg.content()))
                ));
            } else if (msg.role() == MessageRole.ASSISTANT) {
                List<Map<String, Object>> parts = new ArrayList<>();
                if (msg.content() != null && !msg.content().isBlank()) {
                    parts.add(Map.of("text", msg.content()));
                }
                for (LlmToolCall call : msg.toolCalls()) {
                    Map<String, Object> fnPart = new LinkedHashMap<>();
                    fnPart.put("functionCall", Map.of(
                            "name", call.name(),
                            "args", call.arguments()
                    ));
                    if (call.thoughtSignature() != null && !call.thoughtSignature().isBlank()) {
                        fnPart.put("thoughtSignature", call.thoughtSignature());
                    }
                    parts.add(fnPart);
                }
                if (!parts.isEmpty()) {
                    contents.add(Map.of("role", "model", "parts", parts));
                }
            } else if (msg.role() == MessageRole.TOOL) {
                Map<String, Object> responsePayload = parseToolResultObject(msg.content());
                contents.add(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of(
                                "functionResponse", Map.of(
                                        "name", msg.toolName() == null ? "tool" : msg.toolName(),
                                        "response", responsePayload
                                )
                        ))
                ));
            }
        }

        return contents;
    }

    private Map<String, Object> parseToolResultObject(String rawContent) {
        if (rawContent == null || rawContent.isBlank()) {
            return Map.of("result", "");
        }

        try {
            JsonNode node = objectMapper.readTree(rawContent);
            if (node.isObject()) {
                return objectMapper.convertValue(node, MAP_TYPE);
            }

            return Map.of("result", objectMapper.convertValue(node, Object.class));
        } catch (Exception ex) {
            return Map.of("result", rawContent);
        }
    }

    private Map<String, Object> readArgsMap(JsonNode argsNode) {
        if (argsNode == null || !argsNode.isObject()) {
            return Map.of();
        }

        return objectMapper.convertValue(argsNode, MAP_TYPE);
    }

    private static Map<String, Object> toFunctionDeclaration(LlmToolDefinition tool) {
        Map<String, Object> declaration = new LinkedHashMap<>();
        declaration.put("name", tool.name());
        declaration.put("description", tool.description());
        if (!tool.parametersSchema().isEmpty()) {
            declaration.put("parameters", tool.parametersSchema());
        }

        return declaration;
    }
}

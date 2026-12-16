package com.evroute.assistant.domain.service;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.model.ToolExecutionOutcome;
import com.evroute.assistant.domain.model.ToolTrace;
import com.evroute.assistant.domain.port.out.AssistantToolPort;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AssistantAgentOrchestrator {

    private static final String FALLBACK_REPLY_TEXT =
            "EVRoute AI đã hoàn tất tra cứu dữ liệu và cập nhật bản đồ cho bạn. "
                    + "Bạn có thể xem trực tiếp kết quả trên bản đồ hoặc hỏi chi tiết hơn.";

    private final LlmGatewayPort llmGateway;
    private final AssistantToolPort toolPort;
    private final AssistantPromptBuilder promptBuilder;
    private final FollowUpSuggester followUpSuggester;
    private final int maxToolIterations;

    public record OrchestrationResult(
            String reply,
            List<ToolTrace> toolTraces,
            List<MapAction> mapActions,
            List<String> suggestedFollowUps,
            LlmProviderType providerUsed
    ) {
    }

    public AssistantAgentOrchestrator(
            LlmGatewayPort llmGateway,
            AssistantToolPort toolPort,
            AssistantPromptBuilder promptBuilder,
            FollowUpSuggester followUpSuggester,
            int maxToolIterations
    ) {
        this.llmGateway = llmGateway;
        this.toolPort = toolPort;
        this.promptBuilder = promptBuilder;
        this.followUpSuggester = followUpSuggester;
        this.maxToolIterations = Math.max(1, maxToolIterations);
    }

    public OrchestrationResult orchestrate(
            List<LlmMessage> conversationHistory,
            String userMessage,
            ToolExecutionContext context
    ) {
        String systemInstruction = promptBuilder.buildSystemInstruction(context);
        List<LlmToolDefinition> tools = toolPort.definitions(context.isAuthenticated());

        List<LlmMessage> workingMessages = new ArrayList<>();
        if (conversationHistory != null) {
            workingMessages.addAll(conversationHistory);
        }
        workingMessages.add(LlmMessage.user(userMessage));

        List<ToolTrace> traces = new ArrayList<>();
        Map<MapActionType, MapAction> collectedActions = new LinkedHashMap<>();
        LlmProviderType lastProvider = LlmProviderType.GEMINI;

        for (int step = 0; step < maxToolIterations; step++) {
            LlmChatResponse response = llmGateway.chat(new LlmChatRequest(
                    systemInstruction,
                    workingMessages,
                    tools
            ));
            lastProvider = response.providerUsed();

            if (!response.hasToolCalls()) {
                String finalReply = hasText(response.textContent())
                        ? response.textContent().trim()
                        : FALLBACK_REPLY_TEXT;
                return new OrchestrationResult(
                        finalReply,
                        List.copyOf(traces),
                        List.copyOf(collectedActions.values()),
                        followUpSuggester.suggest(traces),
                        lastProvider
                );
            }

            workingMessages.add(LlmMessage.assistantToolCalls(response.textContent(), response.toolCalls()));

            for (LlmToolCall call : response.toolCalls()) {
                ToolExecutionOutcome outcome = toolPort.execute(call, context);
                traces.add(new ToolTrace(outcome.toolName(), outcome.summary(), outcome.succeeded()));
                for (MapAction action : outcome.mapActions()) {
                    mergeMapAction(collectedActions, action);
                }
                workingMessages.add(LlmMessage.toolResult(call.id(), call.name(), outcome.llmPayloadJson()));
            }
        }

        // Max tool iterations reached — request final Vietnamese synthesis without tools.
        LlmChatResponse finalSynthesis = llmGateway.chat(new LlmChatRequest(
                systemInstruction,
                workingMessages,
                List.of()
        ));
        lastProvider = finalSynthesis.providerUsed();
        String finalReply = hasText(finalSynthesis.textContent())
                ? finalSynthesis.textContent().trim()
                : FALLBACK_REPLY_TEXT;

        return new OrchestrationResult(
                finalReply,
                List.copyOf(traces),
                List.copyOf(collectedActions.values()),
                followUpSuggester.suggest(traces),
                lastProvider
        );
    }

    private static void mergeMapAction(Map<MapActionType, MapAction> collectedActions, MapAction incoming) {
        if (incoming.type() != MapActionType.HIGHLIGHT_STATIONS
                || !collectedActions.containsKey(MapActionType.HIGHLIGHT_STATIONS)) {
            collectedActions.put(incoming.type(), incoming);
            return;
        }

        MapAction existing = collectedActions.get(MapActionType.HIGHLIGHT_STATIONS);
        Object existingRaw = existing.payload().get("stations");
        Object incomingRaw = incoming.payload().get("stations");
        if (!(existingRaw instanceof List<?> existingList) || !(incomingRaw instanceof List<?> incomingList)) {
            collectedActions.put(incoming.type(), incoming);
            return;
        }

        Map<String, Map<String, Object>> mergedById = new LinkedHashMap<>();
        appendHighlightStations(mergedById, existingList);
        appendHighlightStations(mergedById, incomingList);

        List<Map<String, Object>> reindexed = new ArrayList<>(Math.min(10, mergedById.size()));
        int rank = 1;
        for (Map<String, Object> station : mergedById.values()) {
            if (reindexed.size() >= 10) {
                break;
            }
            Map<String, Object> copy = new LinkedHashMap<>(station);
            copy.put("rank", rank++);
            reindexed.add(copy);
        }

        Map<String, Object> mergedPayload = new LinkedHashMap<>(incoming.payload());
        mergedPayload.put("stations", reindexed);

        String mergedLabel = "Hiển thị nổi bật " + reindexed.size() + " trạm sạc AI gợi ý trên bản đồ";
        collectedActions.put(
                MapActionType.HIGHLIGHT_STATIONS,
                new MapAction(MapActionType.HIGHLIGHT_STATIONS, mergedLabel, mergedPayload)
        );
    }

    private static void appendHighlightStations(
            Map<String, Map<String, Object>> target,
            List<?> rawList
    ) {
        for (Object item : rawList) {
            if (!(item instanceof Map<?, ?> rawMap)) {
                continue;
            }
            Object idObj = rawMap.get("stationId");
            if (idObj == null || idObj.toString().isBlank()) {
                continue;
            }
            Map<String, Object> typed = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                if (entry.getKey() != null) {
                    typed.put(entry.getKey().toString(), entry.getValue());
                }
            }
            target.putIfAbsent(idObj.toString(), typed);
        }
    }

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }
}


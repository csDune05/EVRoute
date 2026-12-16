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
                    collectedActions.put(action.type(), action);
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

    private static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }
}


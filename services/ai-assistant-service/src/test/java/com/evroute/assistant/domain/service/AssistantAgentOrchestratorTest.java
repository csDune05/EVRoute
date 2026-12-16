package com.evroute.assistant.domain.service;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.LlmChatRequest;
import com.evroute.assistant.domain.model.LlmChatResponse;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.model.ToolExecutionOutcome;
import com.evroute.assistant.domain.port.out.AssistantToolPort;
import com.evroute.assistant.domain.port.out.LlmGatewayPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantAgentOrchestratorTest {

    @Mock
    private LlmGatewayPort llmGateway;

    @Mock
    private AssistantToolPort toolPort;

    private AssistantAgentOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        AssistantPromptBuilder promptBuilder = new AssistantPromptBuilder(new EvVietnamKnowledgeBase());
        FollowUpSuggester suggester = new FollowUpSuggester();
        orchestrator = new AssistantAgentOrchestrator(llmGateway, toolPort, promptBuilder, suggester, 3);
    }

    @Test
    void orchestrate_shouldExecuteToolCallCollectMapActionAndReturnSynthesizedReply() {
        LlmToolDefinition def = new LlmToolDefinition("find_best_charging_station", "Tìm trạm", Map.of());
        when(toolPort.definitions(false)).thenReturn(List.of(def));

        LlmToolCall toolCall = new LlmToolCall("call-1", "find_best_charging_station", Map.of("priorityPreset", "CHEAPEST"));
        when(llmGateway.chat(any(LlmChatRequest.class)))
                .thenReturn(new LlmChatResponse("", List.of(toolCall), LlmProviderType.GEMINI))
                .thenReturn(new LlmChatResponse(
                        "Trạm tối ưu nhất là VinFast Cầu Giấy (1.2 km).",
                        List.of(),
                        LlmProviderType.GEMINI
                ));

        MapAction mapAction = new MapAction(
                MapActionType.SHOW_BEST_STATIONS,
                "Hiển thị Top 5 trạm sạc tối ưu",
                Map.of("priorityPreset", "CHEAPEST")
        );
        when(toolPort.execute(any(LlmToolCall.class), any(ToolExecutionContext.class)))
                .thenReturn(ToolExecutionOutcome.success(
                        "find_best_charging_station",
                        "Đã xếp hạng 5 trạm tối ưu",
                        "{\"recommendations\":[{\"name\":\"VinFast Cầu Giấy\"}]}",
                        List.of(mapAction)
                ));

        var result = orchestrator.orchestrate(
                List.of(),
                "Tìm trạm sạc rẻ nhất gần tôi",
                new ToolExecutionContext(null, null, "trace-1")
        );

        assertThat(result.reply()).contains("VinFast Cầu Giấy");
        assertThat(result.providerUsed()).isEqualTo(LlmProviderType.GEMINI);
        assertThat(result.toolTraces()).hasSize(1);
        assertThat(result.toolTraces().getFirst().succeeded()).isTrue();
        assertThat(result.mapActions()).containsExactly(mapAction);
        assertThat(result.suggestedFollowUps()).isNotEmpty();
    }

    @Test
    void orchestrate_shouldForceFinalTextSynthesisWhenMaxToolIterationsReached() {
        when(toolPort.definitions(false)).thenReturn(List.of(
                new LlmToolDefinition("search_stations", "Tìm trạm", Map.of())
        ));
        LlmToolCall repeatedCall = new LlmToolCall("call-loop", "search_stations", Map.of("q", "Hà Nội"));
        when(llmGateway.chat(any(LlmChatRequest.class)))
                .thenReturn(new LlmChatResponse("", List.of(repeatedCall), LlmProviderType.GROQ))
                .thenReturn(new LlmChatResponse("", List.of(repeatedCall), LlmProviderType.GROQ))
                .thenReturn(new LlmChatResponse("", List.of(repeatedCall), LlmProviderType.GROQ))
                .thenReturn(new LlmChatResponse("Tổng hợp cuối cùng từ Groq.", List.of(), LlmProviderType.GROQ));

        when(toolPort.execute(any(LlmToolCall.class), any(ToolExecutionContext.class)))
                .thenReturn(ToolExecutionOutcome.success("search_stations", "OK", "{\"stations\":[]}", List.of()));

        var result = orchestrator.orchestrate(
                List.of(),
                "Tìm trạm ở Hà Nội",
                new ToolExecutionContext(null, null, "trace-2")
        );

        ArgumentCaptor<LlmChatRequest> captor = ArgumentCaptor.forClass(LlmChatRequest.class);
        verify(llmGateway, times(4)).chat(captor.capture());
        assertThat(captor.getAllValues().getLast().tools()).isEmpty();
        assertThat(result.reply()).isEqualTo("Tổng hợp cuối cùng từ Groq.");
        assertThat(result.providerUsed()).isEqualTo(LlmProviderType.GROQ);
    }

    @Test
    void orchestrate_shouldMergeHighlightStationsAcrossMultipleToolCallsInSameTurn() {
        when(toolPort.definitions(false)).thenReturn(List.of(
                new LlmToolDefinition("search_stations", "Tìm trạm", Map.of())
        ));
        LlmToolCall call1 = new LlmToolCall("call-1", "search_stations", Map.of("q", "cafe"));
        LlmToolCall call2 = new LlmToolCall("call-2", "search_stations", Map.of("q", "coffee"));

        when(llmGateway.chat(any(LlmChatRequest.class)))
                .thenReturn(new LlmChatResponse("", List.of(call1, call2), LlmProviderType.GEMINI))
                .thenReturn(new LlmChatResponse("Đã tổng hợp 2 trạm.", List.of(), LlmProviderType.GEMINI));

        MapAction highlight1 = new MapAction(
                MapActionType.HIGHLIGHT_STATIONS,
                "1 trạm",
                Map.of("stations", List.of(Map.of("rank", 1, "stationId", "id-1", "name", "Trạm 1")))
        );
        MapAction highlight2 = new MapAction(
                MapActionType.HIGHLIGHT_STATIONS,
                "1 trạm",
                Map.of("stations", List.of(Map.of("rank", 1, "stationId", "id-2", "name", "Trạm 2")))
        );

        when(toolPort.execute(any(LlmToolCall.class), any(ToolExecutionContext.class)))
                .thenReturn(ToolExecutionOutcome.success("search_stations", "OK1", "{}", List.of(highlight1)))
                .thenReturn(ToolExecutionOutcome.success("search_stations", "OK2", "{}", List.of(highlight2)));

        var result = orchestrator.orchestrate(
                List.of(),
                "Tìm trạm gần cafe",
                new ToolExecutionContext(null, null, "trace-merge")
        );

        assertThat(result.mapActions()).hasSize(1);
        assertThat(result.mapActions().getFirst().type()).isEqualTo(MapActionType.HIGHLIGHT_STATIONS);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> merged = (List<Map<String, Object>>) result.mapActions()
                .getFirst().payload().get("stations");
        assertThat(merged).hasSize(2);
        assertThat(merged.get(0).get("rank")).isEqualTo(1);
        assertThat(merged.get(1).get("rank")).isEqualTo(2);
    }
}


package com.evroute.assistant.presentation.rest;

import com.evroute.assistant.application.usecase.DeleteConversationUseCase;
import com.evroute.assistant.application.usecase.GetConversationUseCase;
import com.evroute.assistant.application.usecase.ListConversationsUseCase;
import com.evroute.assistant.application.usecase.SendChatMessageUseCase;
import com.evroute.assistant.common.constants.IdentityHeaderConstants;
import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.AssistantReply;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.model.ConversationDetail;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.ToolTrace;
import com.evroute.assistant.infrastructure.config.TraceIdFilter;
import com.evroute.assistant.presentation.rest.mapper.AssistantRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AssistantChatController.class, ConversationController.class})
@Import({
        AssistantRestMapper.class,
        IdentityContextExtractor.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class AssistantChatAndConversationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SendChatMessageUseCase sendChatMessageUseCase;

    @MockitoBean
    private ListConversationsUseCase listConversationsUseCase;

    @MockitoBean
    private GetConversationUseCase getConversationUseCase;

    @MockitoBean
    private DeleteConversationUseCase deleteConversationUseCase;

    @Test
    void postChat_shouldReturn200WithReplyToolTracesAndMapActions() throws Exception {
        UUID msgId = UUID.randomUUID();
        when(sendChatMessageUseCase.execute(any())).thenReturn(new AssistantReply(
                null,
                msgId,
                "Đã tìm thấy 3 trạm sạc nhanh quanh Cầu Giấy.",
                List.of(new ToolTrace("find_best_charging_station", "Đã xếp hạng 3 trạm", true)),
                List.of(new MapAction(MapActionType.SHOW_BEST_STATIONS, "Hiển thị Top 3 trạm", Map.of("count", 3))),
                List.of("Ưu tiên giá rẻ nhất"),
                LlmProviderType.GEMINI,
                420,
                Instant.parse("2026-12-16T09:30:00Z")
        ));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-chat-200")
                        .content("""
                                {
                                  "message": "Tìm trạm sạc nhanh quanh Cầu Giấy",
                                  "clientContext": {
                                    "userLocation": {"latitude": 21.0333, "longitude": 105.7944}
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").value(msgId.toString()))
                .andExpect(jsonPath("$.providerUsed").value("GEMINI"))
                .andExpect(jsonPath("$.toolTraces[0].toolName").value("find_best_charging_station"))
                .andExpect(jsonPath("$.mapActions[0].type").value("SHOW_BEST_STATIONS"))
                .andExpect(jsonPath("$.suggestedFollowUps[0]").value("Ưu tiên giá rẻ nhất"));
    }

    @Test
    void postChat_shouldReturn400WhenMessageIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void postChat_shouldReturn429ProblemDetailsWhenRateLimited() throws Exception {
        when(sendChatMessageUseCase.execute(any()))
                .thenThrow(new DomainException(AssistantErrorCode.RATE_LIMIT_EXCEEDED));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-chat-429")
                        .content("{\"message\": \"Tìm trạm sạc\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"))
                .andExpect(jsonPath("$.traceId").value("trace-chat-429"));
    }

    @Test
    void conversationsEndpoints_shouldRequireIdentityHeaderAndServeHistory() throws Exception {
        mockMvc.perform(get("/api/v1/conversations"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        UUID userId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        Instant now = Instant.parse("2026-12-16T09:40:00Z");
        Conversation conv = new Conversation(convId, userId, "Tìm trạm Cầu Giấy", "Có 3 trạm", now, now);

        when(listConversationsUseCase.execute(any())).thenReturn(List.of(conv));
        when(getConversationUseCase.execute(any())).thenReturn(new ConversationDetail(
                conv,
                List.of(new ChatMessage(
                        UUID.randomUUID(), convId, MessageRole.USER, "Tìm trạm Cầu Giấy",
                        List.of(), List.of(), List.of(), null, null, now
                ))
        ));
        doNothing().when(deleteConversationUseCase).execute(any());

        mockMvc.perform(get("/api/v1/conversations")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(convId.toString()))
                .andExpect(jsonPath("$[0].title").value("Tìm trạm Cầu Giấy"));

        mockMvc.perform(get("/api/v1/conversations/{id}", convId)
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(convId.toString()))
                .andExpect(jsonPath("$.messages[0].role").value("USER"));

        mockMvc.perform(delete("/api/v1/conversations/{id}", convId)
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString()))
                .andExpect(status().isNoContent());
    }
}


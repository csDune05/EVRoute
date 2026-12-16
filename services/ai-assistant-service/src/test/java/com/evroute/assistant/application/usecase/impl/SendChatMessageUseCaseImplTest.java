package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.dto.SendChatMessageCommand;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.AssistantPolicy;
import com.evroute.assistant.domain.model.AssistantReply;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import com.evroute.assistant.domain.port.out.RateLimitPort;
import com.evroute.assistant.domain.service.AssistantAgentOrchestrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendChatMessageUseCaseImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-16T09:00:00Z");

    @Mock
    private AssistantAgentOrchestrator orchestrator;

    @Mock
    private ConversationRepositoryPort conversationRepository;

    @Mock
    private RateLimitPort rateLimitPort;

    private SendChatMessageUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new SendChatMessageUseCaseImpl(
                orchestrator,
                conversationRepository,
                rateLimitPort,
                new AssistantPolicy(12, 15, 50),
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void execute_shouldHandleGuestChatWithoutPersistingConversation() {
        when(rateLimitPort.tryConsume("guest:127.0.0.1", 15)).thenReturn(true);
        when(orchestrator.orchestrate(any(), eq("Tìm trạm sạc gần Cầu Giấy"), any()))
                .thenReturn(new AssistantAgentOrchestrator.OrchestrationResult(
                        "Có 3 trạm sạc nhanh tại Cầu Giấy.",
                        List.of(),
                        List.of(),
                        List.of("Lọc trạm mở cửa"),
                        LlmProviderType.GEMINI
                ));

        AssistantReply reply = useCase.execute(new SendChatMessageCommand(
                null,
                "Tìm trạm sạc gần Cầu Giấy",
                null,
                List.of(),
                null,
                "127.0.0.1",
                "trace-guest"
        ));

        assertThat(reply.conversationId()).isNull();
        assertThat(reply.reply()).contains("Cầu Giấy");
        assertThat(reply.providerUsed()).isEqualTo(LlmProviderType.GEMINI);
        verify(conversationRepository, never()).createConversation(any());
    }

    @Test
    void execute_shouldCreateAndPersistConversationForAuthenticatedUser() {
        UUID userId = UUID.randomUUID();
        AuthenticatedUser user = new AuthenticatedUser(userId, "driver@evroute.vn", "USER", "Bearer tok");
        when(rateLimitPort.tryConsume("user:" + userId, 50)).thenReturn(true);
        when(orchestrator.orchestrate(any(), eq("Đi từ Hoàn Kiếm tới Nội Bài"), any()))
                .thenReturn(new AssistantAgentOrchestrator.OrchestrationResult(
                        "Quãng đường khoảng 27 km.",
                        List.of(),
                        List.of(),
                        List.of(),
                        LlmProviderType.GROQ
                ));
        when(conversationRepository.createConversation(any(Conversation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        AssistantReply reply = useCase.execute(new SendChatMessageCommand(
                null,
                "Đi từ Hoàn Kiếm tới Nội Bài",
                null,
                List.of(),
                user,
                "127.0.0.1",
                "trace-user"
        ));

        assertThat(reply.conversationId()).isNotNull();
        assertThat(reply.providerUsed()).isEqualTo(LlmProviderType.GROQ);
        verify(conversationRepository).createConversation(any(Conversation.class));
        verify(conversationRepository).appendTurnAndUpdateConversation(
                eq(reply.conversationId()), eq(userId), any(), any(), anyString()
        );
    }

    @Test
    void execute_shouldThrowRateLimitExceededWhenQuotaExhausted() {
        when(rateLimitPort.tryConsume(anyString(), anyInt())).thenReturn(false);

        assertThatThrownBy(() -> useCase.execute(new SendChatMessageCommand(
                null, "Xin chào", null, List.of(), null, "1.2.3.4", "trace-429"
        )))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(AssistantErrorCode.RATE_LIMIT_EXCEEDED);
                });
    }
}


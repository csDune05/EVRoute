package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.dto.SendChatMessageCommand;
import com.evroute.assistant.application.usecase.SendChatMessageUseCase;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.AssistantPolicy;
import com.evroute.assistant.domain.model.AssistantReply;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.model.GuestHistoryTurn;
import com.evroute.assistant.domain.model.LlmMessage;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import com.evroute.assistant.domain.port.out.RateLimitPort;
import com.evroute.assistant.domain.service.AssistantAgentOrchestrator;
import com.evroute.assistant.domain.service.ConversationContextMemoryExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SendChatMessageUseCaseImpl implements SendChatMessageUseCase {

    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_PREVIEW_LENGTH = 200;

    private final AssistantAgentOrchestrator orchestrator;
    private final ConversationRepositoryPort conversationRepository;
    private final RateLimitPort rateLimitPort;
    private final AssistantPolicy policy;
    private final Clock clock;

    @Override
    public AssistantReply execute(SendChatMessageCommand command) {
        String trimmedMessage = command.message() == null ? "" : command.message().trim();
        if (trimmedMessage.isEmpty()) {
            throw new DomainException(CommonErrorCode.INVALID_REQUEST, "Tin nhắn gửi tới EVRoute AI không được để trống.");
        }

        enforceRateLimit(command.authenticatedUser(), command.clientIp());

        Instant startedAt = Instant.now(clock);
        AuthenticatedUser user = command.authenticatedUser();
        Conversation activeConversation = null;
        List<ChatMessage> storedMessages = List.of();
        List<LlmMessage> history;

        if (user != null && user.userId() != null) {
            if (command.conversationId() != null) {
                activeConversation = conversationRepository
                        .findConversationByIdAndUserId(command.conversationId(), user.userId())
                        .orElseThrow(() -> new DomainException(AssistantErrorCode.CONVERSATION_NOT_FOUND));
                storedMessages = conversationRepository.findMessagesByConversationId(activeConversation.id());
                history = toLlmHistory(storedMessages);
            } else {
                history = List.of();
            }
        } else {
            history = toGuestHistory(command.recentHistory());
        }

        ClientMapContext enrichedClientContext = ConversationContextMemoryExtractor.enrich(
                command.clientContext(),
                storedMessages
        );
        ToolExecutionContext toolContext = new ToolExecutionContext(
                enrichedClientContext,
                user,
                command.traceId()
        );

        AssistantAgentOrchestrator.OrchestrationResult result =
                orchestrator.orchestrate(history, trimmedMessage, toolContext);

        Instant finishedAt = Instant.now(clock);
        int latencyMs = (int) Math.max(0L, Duration.between(startedAt, finishedAt).toMillis());
        UUID assistantMessageId = UUID.randomUUID();
        UUID conversationId = null;

        if (user != null && user.userId() != null) {
            if (activeConversation == null) {
                activeConversation = conversationRepository.createConversation(new Conversation(
                        UUID.randomUUID(),
                        user.userId(),
                        truncate(trimmedMessage, MAX_TITLE_LENGTH),
                        truncate(result.reply(), MAX_PREVIEW_LENGTH),
                        startedAt,
                        finishedAt
                ));
            }
            conversationId = activeConversation.id();

            ChatMessage userChatMessage = new ChatMessage(
                    UUID.randomUUID(),
                    conversationId,
                    MessageRole.USER,
                    trimmedMessage,
                    List.of(),
                    List.of(),
                    List.of(),
                    null,
                    null,
                    startedAt
            );
            ChatMessage assistantChatMessage = new ChatMessage(
                    assistantMessageId,
                    conversationId,
                    MessageRole.ASSISTANT,
                    result.reply(),
                    result.toolTraces(),
                    result.mapActions(),
                    result.suggestedFollowUps(),
                    result.providerUsed(),
                    latencyMs,
                    finishedAt
            );

            conversationRepository.appendTurnAndUpdateConversation(
                    conversationId,
                    user.userId(),
                    userChatMessage,
                    assistantChatMessage,
                    truncate(result.reply(), MAX_PREVIEW_LENGTH)
            );
        }

        return new AssistantReply(
                conversationId,
                assistantMessageId,
                result.reply(),
                result.toolTraces(),
                result.mapActions(),
                result.suggestedFollowUps(),
                result.providerUsed(),
                latencyMs,
                finishedAt
        );
    }

    private void enforceRateLimit(AuthenticatedUser user, String clientIp) {
        String key;
        int limit;
        if (user != null && user.userId() != null) {
            key = "user:" + user.userId();
            limit = policy.userRequestsPerHour();
        } else {
            String normalizedIp = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
            key = "guest:" + normalizedIp;
            limit = policy.guestRequestsPerHour();
        }

        if (!rateLimitPort.tryConsume(key, limit)) {
            throw new DomainException(AssistantErrorCode.RATE_LIMIT_EXCEEDED);
        }
    }

    private List<LlmMessage> toLlmHistory(List<ChatMessage> storedMessages) {
        if (storedMessages.isEmpty()) {
            return List.of();
        }
        int start = Math.max(0, storedMessages.size() - policy.maxHistoryMessages());
        List<LlmMessage> history = new ArrayList<>();
        for (int i = start; i < storedMessages.size(); i++) {
            ChatMessage msg = storedMessages.get(i);
            if (msg.role() == MessageRole.USER) {
                history.add(LlmMessage.user(msg.content()));
            } else if (msg.role() == MessageRole.ASSISTANT) {
                history.add(LlmMessage.assistantText(msg.content()));
            }
        }
        return history;
    }

    private List<LlmMessage> toGuestHistory(List<GuestHistoryTurn> turns) {
        if (turns == null || turns.isEmpty()) {
            return List.of();
        }
        int start = Math.max(0, turns.size() - policy.maxHistoryMessages());
        List<LlmMessage> history = new ArrayList<>();
        for (int i = start; i < turns.size(); i++) {
            GuestHistoryTurn turn = turns.get(i);
            if (turn.content() == null || turn.content().isBlank()) {
                continue;
            }
            if (turn.role() == MessageRole.USER) {
                history.add(LlmMessage.user(turn.content().trim()));
            } else if (turn.role() == MessageRole.ASSISTANT) {
                history.add(LlmMessage.assistantText(turn.content().trim()));
            }
        }
        return history;
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String singleLine = text.replaceAll("\\s+", " ").trim();
        if (singleLine.length() <= maxLength) {
            return singleLine;
        }
        return singleLine.substring(0, Math.max(1, maxLength - 3)).trim() + "...";
    }
}


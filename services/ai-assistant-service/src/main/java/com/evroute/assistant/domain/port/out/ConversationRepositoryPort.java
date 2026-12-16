package com.evroute.assistant.domain.port.out;

import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.Conversation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepositoryPort {

    Conversation createConversation(Conversation conversation);

    Optional<Conversation> findConversationByIdAndUserId(UUID conversationId, UUID userId);

    List<Conversation> findRecentConversationsByUserId(UUID userId, int limit);

    List<ChatMessage> findMessagesByConversationId(UUID conversationId);

    void appendTurnAndUpdateConversation(
            UUID conversationId,
            UUID userId,
            ChatMessage userMessage,
            ChatMessage assistantMessage,
            String lastMessagePreview
    );

    boolean deleteConversationByIdAndUserId(UUID conversationId, UUID userId);
}


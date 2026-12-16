package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.dto.GetConversationQuery;
import com.evroute.assistant.application.usecase.GetConversationUseCase;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.model.ConversationDetail;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GetConversationUseCaseImpl implements GetConversationUseCase {

    private final ConversationRepositoryPort conversationRepository;

    @Override
    public ConversationDetail execute(GetConversationQuery query) {
        if (query.userId() == null) {
            throw new DomainException(CommonErrorCode.UNAUTHORIZED);
        }

        Conversation conversation = conversationRepository
                .findConversationByIdAndUserId(query.conversationId(), query.userId())
                .orElseThrow(() -> new DomainException(AssistantErrorCode.CONVERSATION_NOT_FOUND));

        List<ChatMessage> messages = conversationRepository.findMessagesByConversationId(conversation.id());
        return new ConversationDetail(conversation, messages);
    }
}


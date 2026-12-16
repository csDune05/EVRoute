package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.dto.ListConversationsQuery;
import com.evroute.assistant.application.usecase.ListConversationsUseCase;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListConversationsUseCaseImpl implements ListConversationsUseCase {

    private final ConversationRepositoryPort conversationRepository;

    @Override
    public List<Conversation> execute(ListConversationsQuery query) {
        if (query.userId() == null) {
            throw new DomainException(CommonErrorCode.UNAUTHORIZED);
        }
        int safeLimit = Math.clamp(query.limit(), 1, 50);
        return conversationRepository.findRecentConversationsByUserId(query.userId(), safeLimit);
    }
}


package com.evroute.assistant.application.usecase.impl;

import com.evroute.assistant.application.dto.DeleteConversationCommand;
import com.evroute.assistant.application.usecase.DeleteConversationUseCase;
import com.evroute.assistant.common.error.CommonErrorCode;
import com.evroute.assistant.common.error.DomainException;
import com.evroute.assistant.domain.error.AssistantErrorCode;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DeleteConversationUseCaseImpl implements DeleteConversationUseCase {

    private final ConversationRepositoryPort conversationRepository;

    @Override
    public void execute(DeleteConversationCommand command) {
        if (command.userId() == null) {
            throw new DomainException(CommonErrorCode.UNAUTHORIZED);
        }

        boolean deleted = conversationRepository
                .deleteConversationByIdAndUserId(command.conversationId(), command.userId());
        if (!deleted) {
            throw new DomainException(AssistantErrorCode.CONVERSATION_NOT_FOUND);
        }
    }
}


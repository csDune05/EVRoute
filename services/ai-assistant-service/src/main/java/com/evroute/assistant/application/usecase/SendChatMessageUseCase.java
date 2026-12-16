package com.evroute.assistant.application.usecase;

import com.evroute.assistant.application.dto.SendChatMessageCommand;
import com.evroute.assistant.domain.model.AssistantReply;

public interface SendChatMessageUseCase {

    AssistantReply execute(SendChatMessageCommand command);
}


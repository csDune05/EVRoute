package com.evroute.assistant.application.usecase;

import com.evroute.assistant.application.dto.DeleteConversationCommand;

public interface DeleteConversationUseCase {

    void execute(DeleteConversationCommand command);
}


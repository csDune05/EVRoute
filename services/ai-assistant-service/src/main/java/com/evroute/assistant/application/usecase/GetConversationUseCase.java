package com.evroute.assistant.application.usecase;

import com.evroute.assistant.application.dto.GetConversationQuery;
import com.evroute.assistant.domain.model.ConversationDetail;

public interface GetConversationUseCase {

    ConversationDetail execute(GetConversationQuery query);
}


package com.evroute.assistant.application.usecase;

import com.evroute.assistant.application.dto.ListConversationsQuery;
import com.evroute.assistant.domain.model.Conversation;

import java.util.List;

public interface ListConversationsUseCase {

    List<Conversation> execute(ListConversationsQuery query);
}


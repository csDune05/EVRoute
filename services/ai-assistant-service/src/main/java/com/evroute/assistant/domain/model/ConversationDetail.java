package com.evroute.assistant.domain.model;

import java.util.List;

public record ConversationDetail(
        Conversation conversation,
        List<ChatMessage> messages
) {

    public ConversationDetail {
        messages = messages == null ? List.of() : List.copyOf(messages);
    }
}


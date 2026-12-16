package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.MessageRole;

public record GuestHistoryTurn(
        MessageRole role,
        String content
) {
}


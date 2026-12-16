package com.evroute.assistant.domain.model;

public record AssistantPolicy(
        int maxHistoryMessages,
        int guestRequestsPerHour,
        int userRequestsPerHour
) {
}


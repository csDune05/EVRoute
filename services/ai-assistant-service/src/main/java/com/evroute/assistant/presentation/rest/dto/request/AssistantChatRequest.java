package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AssistantChatRequest(
        UUID conversationId,

        @NotBlank(message = "nội dung câu hỏi không được để trống")
        @Size(max = 1500, message = "câu hỏi tối đa 1500 ký tự")
        String message,

        @Valid
        ClientMapContextRequest clientContext,

        @Size(max = 10, message = "lịch sử gần đây tối đa 10 lượt")
        List<@Valid GuestHistoryTurnRequest> recentHistory
) {
}


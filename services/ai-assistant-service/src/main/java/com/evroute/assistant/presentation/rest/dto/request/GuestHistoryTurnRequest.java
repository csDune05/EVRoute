package com.evroute.assistant.presentation.rest.dto.request;

import com.evroute.assistant.domain.enums.MessageRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GuestHistoryTurnRequest(
        @NotNull(message = "vai trò tin nhắn là bắt buộc")
        MessageRole role,

        @NotBlank(message = "nội dung tin nhắn lịch sử không được để trống")
        @Size(max = 2000, message = "tin nhắn lịch sử tối đa 2000 ký tự")
        String content
) {
}


package com.evroute.assistant.domain.error;

import com.evroute.assistant.common.error.ErrorCode;

public enum AssistantErrorCode implements ErrorCode {

    AUTH_REQUIRED(
            "AUTH_REQUIRED",
            401,
            "https://evroute.vn/problems/auth-required",
            "Yêu cầu đăng nhập",
            "Vui lòng đăng nhập để sử dụng tính năng lưu lịch sử hội thoại."
    ),
    CONVERSATION_NOT_FOUND(
            "CONVERSATION_NOT_FOUND",
            404,
            "https://evroute.vn/problems/conversation-not-found",
            "Không tìm thấy cuộc hội thoại",
            "Cuộc hội thoại yêu cầu không tồn tại hoặc không thuộc tài khoản của bạn."
    ),
    RATE_LIMIT_EXCEEDED(
            "RATE_LIMIT_EXCEEDED",
            429,
            "https://evroute.vn/problems/rate-limit-exceeded",
            "Vượt quá giới hạn truy vấn",
            "Bạn đã sử dụng hết lượt hỏi EVRoute AI trong khung giờ hiện tại. Vui lòng thử lại sau."
    ),
    LLM_UNAVAILABLE(
            "LLM_UNAVAILABLE",
            503,
            "https://evroute.vn/problems/llm-unavailable",
            "Trợ lý EVRoute AI tạm thời gián đoạn",
            "Các nhà cung cấp mô hình AI hiện chưa sẵn sàng hoặc đang quá tải. Vui lòng thử lại sau ít phút."
    );

    private final String code;
    private final int httpStatus;
    private final String problemType;
    private final String title;
    private final String defaultMessage;

    AssistantErrorCode(
            String code,
            int httpStatus,
            String problemType,
            String title,
            String defaultMessage
    ) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.problemType = problemType;
        this.title = title;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }

    @Override
    public String problemType() {
        return problemType;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}

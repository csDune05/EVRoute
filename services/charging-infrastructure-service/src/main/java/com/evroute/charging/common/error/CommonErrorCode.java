package com.evroute.charging.common.error;

public enum CommonErrorCode implements ErrorCode {

    INVALID_REQUEST(
            "INVALID_REQUEST",
            400,
            "Request không hợp lệ",
            "https://evroute.vn/problems/invalid-request",
            "Tham số truy vấn hoặc đường dẫn không hợp lệ."
    ),
    SERVICE_UNAVAILABLE(
            "SERVICE_UNAVAILABLE",
            503,
            "Dịch vụ tạm thời không khả dụng",
            "https://evroute.vn/problems/service-unavailable",
            "Service tạm thời không thể xử lý request."
    ),
    INTERNAL_ERROR(
            "INTERNAL_ERROR",
            500,
            "Lỗi hệ thống ngoài dự kiến",
            "https://evroute.vn/problems/internal-error",
            "Server gặp lỗi ngoài dự kiến."
    );

    private final String code;
    private final int httpStatus;
    private final String title;
    private final String problemType;
    private final String defaultMessage;

    CommonErrorCode(String code, int httpStatus, String title, String problemType, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.title = title;
        this.problemType = problemType;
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
    public String title() {
        return title;
    }

    @Override
    public String problemType() {
        return problemType;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}

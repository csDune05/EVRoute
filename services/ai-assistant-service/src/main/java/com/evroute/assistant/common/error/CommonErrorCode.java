package com.evroute.assistant.common.error;

public enum CommonErrorCode implements ErrorCode {

    INVALID_REQUEST(
            "INVALID_REQUEST",
            400,
            "https://evroute.vn/problems/invalid-request",
            "Dữ liệu yêu cầu không hợp lệ",
            "Một hoặc nhiều tham số gửi lên không hợp lệ."
    ),
    UNAUTHORIZED(
            "UNAUTHORIZED",
            401,
            "https://evroute.vn/problems/unauthorized",
            "Chưa xác thực người dùng",
            "Vui lòng đăng nhập để tiếp tục."
    ),
    SERVICE_UNAVAILABLE(
            "SERVICE_UNAVAILABLE",
            503,
            "https://evroute.vn/problems/service-unavailable",
            "Dịch vụ tạm thời không khả dụng",
            "Hệ thống tạm thời không thể kết nối tới tài nguyên cần thiết."
    ),
    INTERNAL_ERROR(
            "INTERNAL_ERROR",
            500,
            "https://evroute.vn/problems/internal-error",
            "Lỗi hệ thống nội bộ",
            "Đã xảy ra lỗi không mong muốn trong quá trình xử lý yêu cầu."
    );

    private final String code;
    private final int httpStatus;
    private final String problemType;
    private final String title;
    private final String defaultMessage;

    CommonErrorCode(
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

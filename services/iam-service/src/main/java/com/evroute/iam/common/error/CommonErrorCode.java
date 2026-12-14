package com.evroute.iam.common.error;

public enum CommonErrorCode implements ErrorCode {

    INVALID_REQUEST(
            "INVALID_REQUEST",
            400,
            "https://evroute.vn/problems/invalid-request",
            "Dữ liệu yêu cầu không hợp lệ",
            "Một hoặc nhiều tham số đầu vào không hợp lệ."
    ),
    SERVICE_UNAVAILABLE(
            "SERVICE_UNAVAILABLE",
            503,
            "https://evroute.vn/problems/service-unavailable",
            "Dịch vụ tạm thời không khả dụng",
            "Hệ thống xác thực hoặc cơ sở dữ liệu tạm thời không sẵn sàng."
    ),
    INTERNAL_ERROR(
            "INTERNAL_ERROR",
            500,
            "https://evroute.vn/problems/internal-error",
            "Lỗi hệ thống nội bộ",
            "Đã xảy ra lỗi ngoài dự kiến. Vui lòng thử lại sau."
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

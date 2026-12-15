package com.evroute.gateway.error;

public enum GatewayErrorCode {

    AUTH_REQUIRED(
            "AUTH_REQUIRED",
            401,
            "https://evroute.vn/problems/auth-required",
            "Yêu cầu đăng nhập",
            "Bạn cần đăng nhập hoặc cung cấp token hợp lệ để truy cập tài nguyên này."
    ),
    FORBIDDEN(
            "FORBIDDEN",
            403,
            "https://evroute.vn/problems/forbidden",
            "Không có quyền truy cập",
            "Tài khoản của bạn không đủ quyền thực hiện thao tác này."
    ),
    INTERNAL_ACCESS_DENIED(
            "INTERNAL_ACCESS_DENIED",
            403,
            "https://evroute.vn/problems/internal-access-denied",
            "Truy cập bị từ chối",
            "Đường dẫn nội bộ không được phép truy cập từ bên ngoài."
    ),
    ROUTE_NOT_FOUND(
            "ROUTE_NOT_FOUND",
            404,
            "https://evroute.vn/problems/route-not-found",
            "Không tìm thấy đường dẫn",
            "Đường dẫn API được yêu cầu không tồn tại trên Gateway."
    ),
    SERVICE_UNAVAILABLE(
            "SERVICE_UNAVAILABLE",
            503,
            "https://evroute.vn/problems/service-unavailable",
            "Dịch vụ tạm thời không khả dụng",
            "Không thể kết nối tới microservice đích. Vui lòng thử lại sau."
    ),
    GATEWAY_TIMEOUT(
            "GATEWAY_TIMEOUT",
            504,
            "https://evroute.vn/problems/gateway-timeout",
            "Hết thời gian chờ dịch vụ",
            "Microservice đích phản hồi quá thời gian quy định."
    ),
    INTERNAL_ERROR(
            "INTERNAL_ERROR",
            500,
            "https://evroute.vn/problems/internal-error",
            "Lỗi hệ thống",
            "Gateway gặp sự cố ngoài dự kiến trong quá trình xử lý request."
    );

    private final String code;
    private final int httpStatus;
    private final String problemType;
    private final String title;
    private final String defaultMessage;

    GatewayErrorCode(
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

    public String code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String problemType() {
        return problemType;
    }

    public String title() {
        return title;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}

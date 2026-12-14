package com.evroute.iam.domain.error;

import com.evroute.iam.common.error.ErrorCode;

public enum IamErrorCode implements ErrorCode {

    EMAIL_ALREADY_EXISTS(
            "EMAIL_ALREADY_EXISTS",
            409,
            "https://evroute.vn/problems/email-already-exists",
            "Email đã tồn tại",
            "Địa chỉ email này đã được đăng ký tài khoản."
    ),
    INVALID_CREDENTIALS(
            "INVALID_CREDENTIALS",
            401,
            "https://evroute.vn/problems/invalid-credentials",
            "Thông tin đăng nhập không hợp lệ",
            "Email hoặc mật khẩu không chính xác."
    ),
    ACCOUNT_LOCKED(
            "ACCOUNT_LOCKED",
            403,
            "https://evroute.vn/problems/account-locked",
            "Tài khoản đã bị khóa",
            "Tài khoản của bạn hiện đang bị khóa. Vui lòng liên hệ quản trị viên."
    ),
    INVALID_REFRESH_TOKEN(
            "INVALID_REFRESH_TOKEN",
            401,
            "https://evroute.vn/problems/invalid-refresh-token",
            "Phiên đăng nhập không hợp lệ",
            "Refresh token không hợp lệ, đã hết hạn hoặc đã bị thu hồi."
    ),
    AUTH_REQUIRED(
            "AUTH_REQUIRED",
            401,
            "https://evroute.vn/problems/auth-required",
            "Yêu cầu đăng nhập",
            "Bạn cần đăng nhập để sử dụng chức năng này."
    ),
    FORBIDDEN(
            "FORBIDDEN",
            403,
            "https://evroute.vn/problems/forbidden",
            "Không có quyền truy cập",
            "Tài khoản của bạn không đủ quyền thực hiện thao tác này."
    ),
    USER_NOT_FOUND(
            "USER_NOT_FOUND",
            404,
            "https://evroute.vn/problems/user-not-found",
            "Không tìm thấy người dùng",
            "Không tìm thấy tài khoản người dùng được yêu cầu."
    ),
    VEHICLE_NOT_FOUND(
            "VEHICLE_NOT_FOUND",
            404,
            "https://evroute.vn/problems/vehicle-not-found",
            "Không tìm thấy phương tiện",
            "Không tìm thấy hồ sơ xe điện được yêu cầu."
    ),
    INVALID_CURRENT_PASSWORD(
            "INVALID_CURRENT_PASSWORD",
            400,
            "https://evroute.vn/problems/invalid-current-password",
            "Mật khẩu hiện tại không đúng",
            "Mật khẩu hiện tại bạn nhập không chính xác."
    ),
    CANNOT_MODIFY_SELF(
            "CANNOT_MODIFY_SELF",
            409,
            "https://evroute.vn/problems/cannot-modify-self",
            "Không thể tự thay đổi quyền tài khoản đang đăng nhập",
            "Quản trị viên không thể tự khóa hoặc tự hạ quyền tài khoản của chính mình."
    );

    private final String code;
    private final int httpStatus;
    private final String problemType;
    private final String title;
    private final String defaultMessage;

    IamErrorCode(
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

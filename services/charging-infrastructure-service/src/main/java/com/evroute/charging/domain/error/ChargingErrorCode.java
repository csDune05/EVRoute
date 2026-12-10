package com.evroute.charging.domain.error;

import com.evroute.charging.common.error.ErrorCode;

public enum ChargingErrorCode implements ErrorCode {

    STATION_NOT_FOUND(
            "STATION_NOT_FOUND",
            404,
            "Không tìm thấy trạm",
            "https://evroute.vn/problems/station-not-found",
            "Không tìm thấy trạm tương ứng với định danh được cung cấp."
    ),
    REFERENCE_NOT_FOUND(
            "REFERENCE_NOT_FOUND",
            404,
            "Không tìm thấy dữ liệu tham chiếu",
            "https://evroute.vn/problems/reference-not-found",
            "Dữ liệu tham chiếu được cung cấp không tồn tại."
    ),
    RESOURCE_CONFLICT(
            "RESOURCE_CONFLICT",
            409,
            "Xung đột dữ liệu",
            "https://evroute.vn/problems/resource-conflict",
            "Dữ liệu vi phạm ràng buộc duy nhất hoặc xung đột trạng thái."
    );

    private final String code;
    private final int httpStatus;
    private final String title;
    private final String problemType;
    private final String defaultMessage;

    ChargingErrorCode(
            String code,
            int httpStatus,
            String title,
            String problemType,
            String defaultMessage
    ) {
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

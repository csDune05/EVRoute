package com.evroute.routing.domain.error;

import com.evroute.routing.common.error.ErrorCode;

public enum RouteErrorCode implements ErrorCode {

    ROUTE_NOT_FOUND(
            "ROUTE_NOT_FOUND",
            404,
            "Không tìm thấy tuyến đường",
            "https://evroute.vn/problems/route-not-found",
            "Không tìm thấy tuyến đường kết nối giữa điểm xuất phát và điểm đích trên mạng đường."
    ),
    NO_SUITABLE_STATION_FOUND(
            "NO_SUITABLE_STATION_FOUND",
            404,
            "Không tìm thấy trạm phù hợp",
            "https://evroute.vn/problems/no-suitable-station-found",
            "Không có trạm sạc hoặc đổi pin nào thỏa mãn điều kiện lọc trong phạm vi tìm kiếm."
    ),
    UNREACHABLE_WITH_BATTERY(
            "UNREACHABLE_WITH_BATTERY",
            422,
            "Không đủ pin để hoàn thành hành trình",
            "https://evroute.vn/problems/unreachable-with-battery",
            "Mức pin hiện tại không đủ để di chuyển tới đích hoặc tới trạm sạc phù hợp trong ngưỡng an toàn."
    );

    private final String code;
    private final int httpStatus;
    private final String title;
    private final String problemType;
    private final String defaultMessage;

    RouteErrorCode(String code, int httpStatus, String title, String problemType, String defaultMessage) {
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

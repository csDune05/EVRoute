package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Phản hồi lỗi chuẩn RFC 9457 (application/problem+json)")
public record ProblemDetailsResponse(
        @Schema(description = "URI phân loại lỗi", example = "https://evroute.vn/problems/invalid-request")
        String type,
        @Schema(description = "Tiêu đề ngắn gọn của lỗi", example = "Request không hợp lệ")
        String title,
        @Schema(description = "Mã trạng thái HTTP", example = "400")
        int status,
        @Schema(description = "Mô tả chi tiết lỗi", example = "origin.latitude: phải nằm trong khoảng [-90, 90]")
        String detail,
        @Schema(description = "Đường dẫn API phát sinh lỗi", example = "/api/v1/routes/point-to-point")
        String instance,
        @Schema(description = "Mã lỗi nghiệp vụ nội bộ", example = "INVALID_REQUEST")
        String code,
        @Schema(description = "Mã truy vết request xuyên suốt log và Gateway", example = "9a7f3c2e1b4d8e01")
        String traceId,
        @Schema(description = "Danh sách lỗi chi tiết theo từng trường dữ liệu (nếu có)")
        List<ValidationErrorResponse> errors
) {
}

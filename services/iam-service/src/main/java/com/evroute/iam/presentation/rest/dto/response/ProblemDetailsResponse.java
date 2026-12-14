package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Cấu trúc lỗi chuẩn RFC 9457 (application/problem+json).")
public record ProblemDetailsResponse(
        @Schema(description = "URI định danh loại lỗi.")
        String type,
        @Schema(description = "Tiêu đề ngắn gọn của lỗi.")
        String title,
        @Schema(description = "Mã trạng thái HTTP.", example = "400")
        int status,
        @Schema(description = "Mô tả chi tiết lỗi.")
        String detail,
        @Schema(description = "Đường dẫn request phát sinh lỗi.")
        String instance,
        @Schema(description = "Mã lỗi nghiệp vụ nội bộ.", example = "INVALID_REQUEST")
        String code,
        @Schema(description = "Mã truy vết request.", example = "a1b2c3d4e5f60718")
        String traceId,
        @Schema(description = "Danh sách lỗi từng trường dữ liệu (nếu có).")
        List<ValidationErrorResponse> errors
) {
}

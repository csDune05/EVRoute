package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết một lỗi kiểm tra hợp lệ ở cấp trường dữ liệu")
public record ValidationErrorResponse(
        @Schema(description = "Tên trường dữ liệu bị lỗi", example = "origin.latitude")
        String field,
        @Schema(description = "Mô tả lý do không hợp lệ", example = "phải nằm trong khoảng [-90, 90]")
        String message
) {
}

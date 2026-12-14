package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết lỗi kiểm tra dữ liệu của một trường cụ thể.")
public record ValidationErrorResponse(
        @Schema(description = "Tên trường dữ liệu bị lỗi.", example = "email")
        String field,
        @Schema(description = "Mô tả lỗi bằng tiếng Việt.", example = "định dạng email không hợp lệ")
        String message
) {
}

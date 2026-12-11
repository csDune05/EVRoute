package com.evroute.charging.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Cấu trúc lỗi chuẩn RFC 9457 (application/problem+json).")
public record ProblemDetailsResponse(
        @Schema(description = "URI phân loại lỗi.", example = "https://evroute.vn/problems/invalid-request")
        String type,
        @Schema(description = "Tiêu đề ngắn gọn của lỗi.", example = "Request không hợp lệ")
        String title,
        @Schema(description = "Mã HTTP status.", example = "400")
        int status,
        @Schema(description = "Mô tả chi tiết lỗi.", example = "Request có 2 tham số không hợp lệ.")
        String detail,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "Đường dẫn request gặp lỗi.", example = "/api/v1/stations")
        String instance,
        @Schema(description = "Mã lỗi ổn định của EVRoute.", example = "INVALID_REQUEST")
        String code,
        @Schema(description = "Trace ID dùng để đối chiếu log.", example = "8dd2460e6ec14b33")
        String traceId,
        @JsonInclude(JsonInclude.Include.NON_EMPTY)
        @Schema(description = "Danh sách chi tiết từng tham số không hợp lệ (nếu có).")
        List<ValidationErrorResponse> errors
) {

    public ProblemDetailsResponse {
        errors = errors == null ? List.of() : List.copyOf(errors);
    }
}

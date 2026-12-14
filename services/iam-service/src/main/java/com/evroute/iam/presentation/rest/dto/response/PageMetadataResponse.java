package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin phân trang chuẩn EVRoute.")
public record PageMetadataResponse(
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}

package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.common.model.PageMetadata;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Thông tin phân trang chuẩn của kết quả truy vấn.")
public record PageMetadataResponse(
        @Schema(description = "Chỉ số trang hiện tại (bắt đầu từ 0).", example = "0")
        int page,
        @Schema(description = "Kích thước trang.", example = "20")
        int size,
        @Schema(description = "Tổng số bản ghi khớp điều kiện.", example = "1460")
        long totalElements,
        @Schema(description = "Tổng số trang.", example = "73")
        int totalPages,
        @Schema(description = "Có phải trang đầu tiên không.", example = "true")
        boolean first,
        @Schema(description = "Có phải trang cuối cùng không.", example = "false")
        boolean last
) {

    public static PageMetadataResponse from(PageMetadata metadata) {
        return new PageMetadataResponse(
                metadata.page(),
                metadata.size(),
                metadata.totalElements(),
                metadata.totalPages(),
                metadata.first(),
                metadata.last()
        );
    }
}

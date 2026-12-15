package com.evroute.charging.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Kết quả cập nhật ảnh đại diện cho trạm sạc/đổi pin.")
public record StationImageResponse(
        @Schema(description = "UUID của trạm.")
        UUID stationId,
        @Schema(description = "Đường dẫn công khai của ảnh trạm lưu trên MinIO (đi qua API Gateway).")
        String imageUrl
) {
}


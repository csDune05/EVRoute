package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Trạng thái sẵn sàng của IAM Service.")
public record HealthResponse(
        @Schema(description = "Trạng thái tổng thể.", example = "ok")
        String status,
        @Schema(description = "Tên microservice.", example = "iam-service")
        String service,
        @Schema(description = "Thời điểm kiểm tra (UTC).")
        Instant timestamp
) {
}

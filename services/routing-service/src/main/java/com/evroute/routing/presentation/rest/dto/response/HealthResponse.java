package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Trạng thái sức khỏe của Routing Service")
public record HealthResponse(
        @Schema(description = "Trạng thái hoạt động", example = "ok")
        String status,
        @Schema(description = "Tên microservice", example = "routing-service")
        String service,
        @Schema(description = "Thời điểm kiểm tra (UTC)", example = "2026-12-11T10:15:30Z")
        Instant timestamp
) {
}

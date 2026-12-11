package com.evroute.charging.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;

import java.time.Instant;
import java.util.List;

@Schema(description = "Payload cập nhật số chỗ trống / pin sẵn sàng quan sát của trạm.")
public record UpdateStationAvailabilityRequest(
        @Schema(description = "Thời điểm quan sát (UTC); bỏ trống sẽ lấy thời điểm hiện tại theo Clock.",
                example = "2026-12-10T10:30:00Z", nullable = true)
        Instant observedAt,

        @Schema(description = "Danh sách cập nhật năng lực sạc.")
        List<@Valid ChargingAvailabilityPatchRequest> charging,

        @Schema(description = "Danh sách cập nhật tủ đổi pin.")
        List<@Valid SwapAvailabilityPatchRequest> batterySwap
) {
}

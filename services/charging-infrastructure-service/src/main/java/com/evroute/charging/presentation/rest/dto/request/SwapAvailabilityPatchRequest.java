package com.evroute.charging.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "Cập nhật số liệu khả dụng của một tủ đổi pin.")
public record SwapAvailabilityPatchRequest(
        @NotNull(message = "capabilityId không được để trống")
        @Schema(description = "UUID của swap_capability thuộc trạm.")
        UUID capabilityId,

        @Min(value = 0, message = "operationalSlotCount không được âm")
        @Schema(description = "Tùy chọn cập nhật số ngăn tủ đang vận hành; bỏ trống để giữ nguyên.",
                example = "12", nullable = true)
        Integer operationalSlotCount,

        @Min(value = 0, message = "readyBatteryCount không được âm")
        @Schema(description = "Số pin đầy sẵn sàng đổi (null biểu thị chưa rõ).",
                example = "8", nullable = true)
        Integer readyBatteryCount
) {
}

package com.evroute.charging.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "Cập nhật số liệu khả dụng của một năng lực sạc.")
public record ChargingAvailabilityPatchRequest(
        @NotNull(message = "capabilityId không được để trống")
        @Schema(description = "UUID của charging_capability thuộc trạm.")
        UUID capabilityId,

        @Min(value = 0, message = "operationalPortCount không được âm")
        @Schema(description = "Tùy chọn cập nhật số cổng đang vận hành; bỏ trống để giữ nguyên.",
                example = "4", nullable = true)
        Integer operationalPortCount,

        @Min(value = 0, message = "availablePortCount không được âm")
        @Schema(description = "Số cổng sạc đang trống quan sát được (null biểu thị chưa rõ).",
                example = "2", nullable = true)
        Integer availablePortCount
) {
}

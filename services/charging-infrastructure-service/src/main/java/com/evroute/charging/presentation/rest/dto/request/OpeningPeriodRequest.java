package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.OpeningPeriodType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Schema(description = "Một khung giờ mở cửa trong ngày.")
public record OpeningPeriodRequest(
        @NotNull(message = "periodNumber không được để trống")
        @Min(value = 1, message = "periodNumber phải lớn hơn hoặc bằng 1")
        @Schema(description = "Số thứ tự khung giờ trong ngày (>= 1).", example = "1")
        Integer periodNumber,

        @NotNull(message = "type không được để trống")
        @Schema(description = "Kiểu khung giờ: TIME_RANGE, OPEN_24_HOURS hoặc CLOSED.", example = "OPEN_24_HOURS")
        OpeningPeriodType type,

        @Pattern(
                regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$",
                message = "opensAt phải theo định dạng HH:mm hoặc HH:mm:ss"
        )
        @Schema(description = "Giờ mở cửa (bắt buộc khi TIME_RANGE).", example = "08:00:00", nullable = true)
        String opensAt,

        @Pattern(
                regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$",
                message = "closesAt phải theo định dạng HH:mm hoặc HH:mm:ss"
        )
        @Schema(description = "Giờ đóng cửa (bắt buộc khi TIME_RANGE).", example = "22:00:00", nullable = true)
        String closesAt
) {
}

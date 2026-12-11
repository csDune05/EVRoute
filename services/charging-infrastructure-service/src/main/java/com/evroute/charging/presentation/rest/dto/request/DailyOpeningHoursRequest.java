package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.DayOfWeekCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Schema(description = "Lịch hoạt động cho một ngày trong tuần.")
public record DailyOpeningHoursRequest(
        @NotNull(message = "dayOfWeek không được để trống")
        @Schema(description = "Thứ trong tuần.", example = "MONDAY")
        DayOfWeekCode dayOfWeek,

        @NotEmpty(message = "periods phải có ít nhất một khung giờ")
        @Schema(description = "Danh sách các khung giờ hoạt động trong ngày.")
        List<@Valid OpeningPeriodRequest> periods
) {
}

package com.evroute.charging.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Năng lực đổi pin của dịch vụ BATTERY_SWAP.")
public record SwapCapabilityWriteRequest(
        @Size(max = 150, message = "compatibleBatteryType không được vượt quá 150 ký tự")
        @Schema(description = "Loại pin tương thích.", example = "Selex BP-48V", nullable = true)
        String compatibleBatteryType,

        @DecimalMin(value = "0.0", inclusive = false, message = "batteryCapacityKwh phải lớn hơn 0")
        @Schema(description = "Dung lượng mỗi viên pin (kWh).", example = "1.5", nullable = true)
        BigDecimal batteryCapacityKwh,

        @Min(value = 0, message = "totalCabinetCount không được âm")
        @Schema(description = "Tổng số tủ đổi pin.", example = "1", nullable = true)
        Integer totalCabinetCount,

        @Min(value = 0, message = "operationalCabinetCount không được âm")
        @Schema(description = "Số tủ đang hoạt động.", example = "1", nullable = true)
        Integer operationalCabinetCount,

        @Min(value = 0, message = "totalSlotCount không được âm")
        @Schema(description = "Tổng số ngăn chứa pin.", example = "12", nullable = true)
        Integer totalSlotCount,

        @Min(value = 0, message = "operationalSlotCount không được âm")
        @Schema(description = "Số ngăn tủ đang hoạt động.", example = "12", nullable = true)
        Integer operationalSlotCount,

        @Min(value = 0, message = "readyBatteryCount không được âm")
        @Schema(description = "Số pin đầy sẵn sàng đổi.", example = "8", nullable = true)
        Integer readyBatteryCount,

        @Schema(description = "Thời điểm quan sát availability.", nullable = true)
        Instant availabilityObservedAt,

        @Size(max = 500, message = "note không được vượt quá 500 ký tự")
        @Schema(description = "Ghi chú thêm.", nullable = true)
        String note
) {
}

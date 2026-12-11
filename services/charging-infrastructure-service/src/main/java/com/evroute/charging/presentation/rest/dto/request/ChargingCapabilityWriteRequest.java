package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Năng lực sạc của dịch vụ CAR_CHARGING hoặc MOTORBIKE_CHARGING.")
public record ChargingCapabilityWriteRequest(
        @Size(max = 50, message = "connectorTypeCode không được vượt quá 50 ký tự")
        @Schema(description = "Mã đầu nối từ GET /api/v1/connector-types.", example = "CCS2", nullable = true)
        String connectorTypeCode,

        @Schema(description = "Loại dòng điện (AC, DC, UNKNOWN).", example = "DC")
        ChargingCurrentType currentType,

        @DecimalMin(value = "0.0", inclusive = false, message = "maxPowerKw phải lớn hơn 0")
        @Schema(description = "Công suất sạc tối đa (kW).", example = "60", nullable = true)
        BigDecimal maxPowerKw,

        @Min(value = 0, message = "totalChargerCount không được âm")
        @Schema(description = "Tổng số trụ sạc.", example = "2", nullable = true)
        Integer totalChargerCount,

        @Min(value = 0, message = "operationalChargerCount không được âm")
        @Schema(description = "Số trụ sạc đang hoạt động.", example = "2", nullable = true)
        Integer operationalChargerCount,

        @Min(value = 0, message = "totalPortCount không được âm")
        @Schema(description = "Tổng số cổng sạc.", example = "4", nullable = true)
        Integer totalPortCount,

        @Min(value = 0, message = "operationalPortCount không được âm")
        @Schema(description = "Số cổng sạc đang vận hành.", example = "4", nullable = true)
        Integer operationalPortCount,

        @Min(value = 0, message = "availablePortCount không được âm")
        @Schema(description = "Số cổng sạc trống quan sát được.", example = "3", nullable = true)
        Integer availablePortCount,

        @Schema(description = "Thời điểm quan sát availability (mặc định giờ hiện tại nếu có availablePortCount).",
                nullable = true)
        Instant availabilityObservedAt,

        @Size(max = 500, message = "note không được vượt quá 500 ký tự")
        @Schema(description = "Ghi chú thêm.", nullable = true)
        String note
) {
}

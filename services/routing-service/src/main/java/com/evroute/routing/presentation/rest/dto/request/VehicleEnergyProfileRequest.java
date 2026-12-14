package com.evroute.routing.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Thông số pin và mức tiêu hao năng lượng của xe điện")
public record VehicleEnergyProfileRequest(
        @NotNull(message = "dung lượng pin không được để trống")
        @DecimalMin(value = "0.1", message = "dung lượng pin phải lớn hơn 0")
        @DecimalMax(value = "250.0", message = "dung lượng pin tối đa là 250 kWh")
        @Schema(description = "Dung lượng pin khả dụng (kWh)", example = "59.6", requiredMode = Schema.RequiredMode.REQUIRED)
        Double batteryCapacityKwh,

        @NotNull(message = "mức pin hiện tại không được để trống")
        @DecimalMin(value = "1.0", message = "mức pin hiện tại phải nằm trong [1, 100]")
        @DecimalMax(value = "100.0", message = "mức pin hiện tại phải nằm trong [1, 100]")
        @Schema(description = "Mức pin hiện tại (%)", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
        Double currentSocPercent,

        @DecimalMin(value = "5.0", message = "ngưỡng pin tối thiểu khi tới nơi phải nằm trong [5, 80]")
        @DecimalMax(value = "80.0", message = "ngưỡng pin tối thiểu khi tới nơi phải nằm trong [5, 80]")
        @Schema(description = "Ngưỡng pin dự phòng tối thiểu (%)", example = "15", defaultValue = "15")
        Double minArrivalSocPercent,

        @DecimalMin(value = "20.0", message = "mức pin mục tiêu sau khi sạc phải nằm trong [20, 100]")
        @DecimalMax(value = "100.0", message = "mức pin mục tiêu sau khi sạc phải nằm trong [20, 100]")
        @Schema(description = "Mức pin mục tiêu sau mỗi lần sạc (%)", example = "80", defaultValue = "80")
        Double targetChargeSocPercent,

        @NotNull(message = "mức tiêu hao năng lượng không được để trống")
        @DecimalMin(value = "0.1", message = "mức tiêu hao phải lớn hơn 0")
        @DecimalMax(value = "100.0", message = "mức tiêu hao tối đa là 100 kWh/100km")
        @Schema(description = "Mức tiêu hao năng lượng (kWh/100km)", example = "16.5", requiredMode = Schema.RequiredMode.REQUIRED)
        Double consumptionKwhPer100Km,

        @DecimalMin(value = "0.1", message = "công suất sạc tối đa của xe phải lớn hơn 0")
        @Schema(description = "Công suất sạc tối đa xe hỗ trợ (kW)", example = "120")
        Double maxVehicleChargePowerKw
) {
}

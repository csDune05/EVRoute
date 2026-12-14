package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Yêu cầu thêm mới hoặc cập nhật hồ sơ xe điện cá nhân.")
public record UpsertUserVehicleRequest(
        @NotBlank(message = "tên xe không được để trống")
        @Size(max = IamDefaults.MAX_VEHICLE_NICKNAME_LENGTH, message = "tên xe tối đa 80 ký tự")
        @Schema(example = "VinFast VF 8 Plus")
        String nickname,

        @NotNull(message = "loại phương tiện không được để trống")
        @Schema(example = "CAR")
        VehicleProfileCode vehicleProfileCode,

        @NotNull(message = "dung lượng pin không được để trống")
        @DecimalMin(value = "0.01", message = "dung lượng pin phải lớn hơn 0")
        @Schema(example = "87.7")
        BigDecimal batteryCapacityKwh,

        @NotNull(message = "mức tiêu thụ điện không được để trống")
        @DecimalMin(value = "0.01", message = "mức tiêu thụ điện phải lớn hơn 0")
        @Schema(example = "18.5")
        BigDecimal consumptionKwhPer100km,

        @Size(max = 50, message = "mã cổng sạc ưa thích tối đa 50 ký tự")
        @Schema(example = "CCS2", nullable = true)
        String preferredConnectorCode,

        @Schema(description = "Đặt làm xe mặc định cho Trip Planner.", example = "true")
        Boolean isDefault
) {
}

package com.evroute.iam.presentation.rest.dto.response;

import com.evroute.iam.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Thông tin hồ sơ xe điện cá nhân của người dùng.")
public record UserVehicleResponse(
        UUID id,
        String nickname,
        VehicleProfileCode vehicleProfileCode,
        BigDecimal batteryCapacityKwh,
        BigDecimal consumptionKwhPer100km,
        String preferredConnectorCode,
        boolean isDefault,
        Instant createdAt,
        Instant updatedAt
) {
}

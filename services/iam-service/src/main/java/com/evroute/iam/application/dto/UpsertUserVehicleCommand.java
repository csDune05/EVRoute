package com.evroute.iam.application.dto;

import com.evroute.iam.domain.enums.VehicleProfileCode;

import java.math.BigDecimal;
import java.util.UUID;

public record UpsertUserVehicleCommand(
        UUID userId,
        UUID vehicleId,
        String nickname,
        VehicleProfileCode vehicleProfileCode,
        BigDecimal batteryCapacityKwh,
        BigDecimal consumptionKwhPer100km,
        String preferredConnectorCode,
        boolean isDefault
) {
}

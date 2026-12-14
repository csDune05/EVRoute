package com.evroute.iam.domain.model.entity;

import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.VehicleProfileCode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record UserVehicle(
        UUID id,
        UUID userId,
        String nickname,
        VehicleProfileCode vehicleProfileCode,
        BigDecimal batteryCapacityKwh,
        BigDecimal consumptionKwhPer100km,
        String preferredConnectorCode,
        boolean isDefault,
        Instant createdAt,
        Instant updatedAt
) {

    public UserVehicle {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(userId, "userId must not be null");
        if (nickname == null || nickname.isBlank()) {
            throw DomainException.invalidField("nickname", "tên xe không được để trống");
        }
        nickname = nickname.trim();
        if (nickname.length() > IamDefaults.MAX_VEHICLE_NICKNAME_LENGTH) {
            throw DomainException.invalidField(
                    "nickname",
                    "vượt quá độ dài tối đa " + IamDefaults.MAX_VEHICLE_NICKNAME_LENGTH + " ký tự"
            );
        }
        Objects.requireNonNull(vehicleProfileCode, "vehicleProfileCode must not be null");
        if (batteryCapacityKwh == null || batteryCapacityKwh.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("batteryCapacityKwh", "dung lượng pin phải lớn hơn 0");
        }
        if (consumptionKwhPer100km == null || consumptionKwhPer100km.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("consumptionKwhPer100km", "mức tiêu thụ điện phải lớn hơn 0");
        }
        preferredConnectorCode = (preferredConnectorCode == null || preferredConnectorCode.isBlank())
                ? null
                : preferredConnectorCode.trim();
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }
}

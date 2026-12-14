package com.evroute.iam.infrastructure.persistence.entity;

import com.evroute.iam.domain.enums.VehicleProfileCode;
import com.evroute.iam.domain.model.entity.UserVehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_vehicles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserVehicleJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "nickname", nullable = false, length = 80)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_profile_code", nullable = false, length = 20)
    private VehicleProfileCode vehicleProfileCode;

    @Column(name = "battery_capacity_kwh", nullable = false, precision = 6, scale = 2)
    private BigDecimal batteryCapacityKwh;

    @Column(name = "consumption_kwh_per_100km", nullable = false, precision = 6, scale = 2)
    private BigDecimal consumptionKwhPer100km;

    @Column(name = "preferred_connector_code", length = 50)
    private String preferredConnectorCode;

    @Column(name = "is_default", nullable = false)
    private boolean defaultVehicle;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static UserVehicleJpaEntity fromDomain(UserVehicle vehicle) {
        UserVehicleJpaEntity entity = new UserVehicleJpaEntity();
        entity.id = vehicle.id();
        entity.userId = vehicle.userId();
        entity.nickname = vehicle.nickname();
        entity.vehicleProfileCode = vehicle.vehicleProfileCode();
        entity.batteryCapacityKwh = vehicle.batteryCapacityKwh();
        entity.consumptionKwhPer100km = vehicle.consumptionKwhPer100km();
        entity.preferredConnectorCode = vehicle.preferredConnectorCode();
        entity.defaultVehicle = vehicle.isDefault();
        entity.createdAt = vehicle.createdAt();
        entity.updatedAt = vehicle.updatedAt();

        return entity;
    }

    public UserVehicle toDomain() {
        return new UserVehicle(
                id,
                userId,
                nickname,
                vehicleProfileCode,
                batteryCapacityKwh,
                consumptionKwhPer100km,
                preferredConnectorCode,
                defaultVehicle,
                createdAt,
                updatedAt
        );
    }
}

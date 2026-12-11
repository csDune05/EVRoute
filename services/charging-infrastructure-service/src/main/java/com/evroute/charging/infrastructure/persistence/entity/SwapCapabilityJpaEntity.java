package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.common.error.DomainException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "swap_capabilities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SwapCapabilityJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "station_service_id", nullable = false)
    private UUID stationServiceId;

    @Column(name = "compatible_battery_type", length = 150)
    private String compatibleBatteryType;

    @Column(name = "battery_capacity_kwh", precision = 6, scale = 2)
    private BigDecimal batteryCapacityKwh;

    @Column(name = "total_cabinet_count")
    private Integer totalCabinetCount;

    @Column(name = "operational_cabinet_count")
    private Integer operationalCabinetCount;

    @Column(name = "total_slot_count")
    private Integer totalSlotCount;

    @Column(name = "operational_slot_count")
    private Integer operationalSlotCount;

    @Column(name = "ready_battery_count")
    private Integer readyBatteryCount;

    @Column(name = "availability_observed_at")
    private Instant availabilityObservedAt;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static SwapCapabilityJpaEntity create(
            UUID id,
            UUID stationServiceId,
            String compatibleBatteryType,
            BigDecimal batteryCapacityKwh,
            Integer totalCabinetCount,
            Integer operationalCabinetCount,
            Integer totalSlotCount,
            Integer operationalSlotCount,
            Integer readyBatteryCount,
            Instant availabilityObservedAt,
            String note,
            Instant now
    ) {
        SwapCapabilityJpaEntity entity = new SwapCapabilityJpaEntity();
        entity.id = id;
        entity.stationServiceId = stationServiceId;
        entity.compatibleBatteryType = compatibleBatteryType;
        entity.batteryCapacityKwh = batteryCapacityKwh;
        entity.totalCabinetCount = totalCabinetCount;
        entity.operationalCabinetCount = operationalCabinetCount;
        entity.totalSlotCount = totalSlotCount;
        entity.operationalSlotCount = operationalSlotCount;
        entity.readyBatteryCount = readyBatteryCount;
        entity.availabilityObservedAt = availabilityObservedAt;
        entity.note = note;
        entity.createdAt = now;
        entity.updatedAt = now;

        return entity;
    }

    public void updateAvailability(
            Integer newOperationalSlotCount,
            Integer newReadyBatteryCount,
            Instant observedAt,
            Instant now
    ) {
        Integer effectiveOperational = newOperationalSlotCount != null
                ? newOperationalSlotCount
                : this.operationalSlotCount;

        if (this.totalSlotCount != null && effectiveOperational != null
                && effectiveOperational > this.totalSlotCount) {
            throw DomainException.invalidField(
                    "operationalSlotCount",
                    "không được vượt quá totalSlotCount (" + this.totalSlotCount + ")"
            );
        }
        if (effectiveOperational != null && newReadyBatteryCount != null
                && newReadyBatteryCount > effectiveOperational) {
            throw DomainException.invalidField(
                    "readyBatteryCount",
                    "không được vượt quá operationalSlotCount (" + effectiveOperational + ")"
            );
        }
        if (this.totalSlotCount != null && newReadyBatteryCount != null
                && newReadyBatteryCount > this.totalSlotCount) {
            throw DomainException.invalidField(
                    "readyBatteryCount",
                    "không được vượt quá totalSlotCount (" + this.totalSlotCount + ")"
            );
        }

        this.operationalSlotCount = effectiveOperational;
        this.readyBatteryCount = newReadyBatteryCount;
        this.availabilityObservedAt = observedAt;
        this.updatedAt = now;
    }
}

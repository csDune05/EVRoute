package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "charging_capabilities")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChargingCapabilityJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "station_service_id", nullable = false)
    private UUID stationServiceId;

    @Column(name = "connector_type_id")
    private Short connectorTypeId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "current_type", nullable = false, columnDefinition = "current_type")
    private ChargingCurrentType currentType;

    @Column(name = "max_power_kw", precision = 8, scale = 2)
    private BigDecimal maxPowerKw;

    @Column(name = "total_charger_count")
    private Integer totalChargerCount;

    @Column(name = "operational_charger_count")
    private Integer operationalChargerCount;

    @Column(name = "total_port_count")
    private Integer totalPortCount;

    @Column(name = "operational_port_count")
    private Integer operationalPortCount;

    @Column(name = "available_port_count")
    private Integer availablePortCount;

    @Column(name = "availability_observed_at")
    private Instant availabilityObservedAt;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static ChargingCapabilityJpaEntity create(
            UUID id,
            UUID stationServiceId,
            Short connectorTypeId,
            ChargingCurrentType currentType,
            BigDecimal maxPowerKw,
            Integer totalChargerCount,
            Integer operationalChargerCount,
            Integer totalPortCount,
            Integer operationalPortCount,
            Integer availablePortCount,
            Instant availabilityObservedAt,
            String note,
            Instant now
    ) {
        ChargingCapabilityJpaEntity entity = new ChargingCapabilityJpaEntity();
        entity.id = id;
        entity.stationServiceId = stationServiceId;
        entity.connectorTypeId = connectorTypeId;
        entity.currentType = currentType;
        entity.maxPowerKw = maxPowerKw;
        entity.totalChargerCount = totalChargerCount;
        entity.operationalChargerCount = operationalChargerCount;
        entity.totalPortCount = totalPortCount;
        entity.operationalPortCount = operationalPortCount;
        entity.availablePortCount = availablePortCount;
        entity.availabilityObservedAt = availabilityObservedAt;
        entity.note = note;
        entity.createdAt = now;
        entity.updatedAt = now;

        return entity;
    }

    public void updateAvailability(
            Integer newOperationalPortCount,
            Integer newAvailablePortCount,
            Instant observedAt,
            Instant now
    ) {
        Integer effectiveOperational = newOperationalPortCount != null
                ? newOperationalPortCount
                : this.operationalPortCount;

        if (this.totalPortCount != null && effectiveOperational != null
                && effectiveOperational > this.totalPortCount) {
            throw DomainException.invalidField(
                    "operationalPortCount",
                    "không được vượt quá totalPortCount (" + this.totalPortCount + ")"
            );
        }
        if (effectiveOperational != null && newAvailablePortCount != null
                && newAvailablePortCount > effectiveOperational) {
            throw DomainException.invalidField(
                    "availablePortCount",
                    "không được vượt quá operationalPortCount (" + effectiveOperational + ")"
            );
        }
        if (this.totalPortCount != null && newAvailablePortCount != null
                && newAvailablePortCount > this.totalPortCount) {
            throw DomainException.invalidField(
                    "availablePortCount",
                    "không được vượt quá totalPortCount (" + this.totalPortCount + ")"
            );
        }

        this.operationalPortCount = effectiveOperational;
        this.availablePortCount = newAvailablePortCount;
        this.availabilityObservedAt = observedAt;
        this.updatedAt = now;
    }
}

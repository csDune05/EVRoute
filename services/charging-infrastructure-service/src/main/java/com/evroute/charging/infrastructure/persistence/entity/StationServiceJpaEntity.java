package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "station_services")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StationServiceJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "operator_id", nullable = false)
    private UUID operatorId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "service_type", nullable = false, columnDefinition = "service_type")
    private StationServiceType serviceType;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "service_status")
    private StationServiceStatus status;

    @Column(name = "status_updated_at")
    private Instant statusUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static StationServiceJpaEntity create(
            UUID id,
            UUID stationId,
            UUID operatorId,
            StationServiceType serviceType,
            StationServiceStatus status,
            Instant now
    ) {
        StationServiceJpaEntity entity = new StationServiceJpaEntity();
        entity.id = id;
        entity.stationId = stationId;
        entity.operatorId = operatorId;
        entity.serviceType = serviceType;
        entity.status = status;
        entity.statusUpdatedAt = now;
        entity.createdAt = now;
        entity.updatedAt = now;

        return entity;
    }
}

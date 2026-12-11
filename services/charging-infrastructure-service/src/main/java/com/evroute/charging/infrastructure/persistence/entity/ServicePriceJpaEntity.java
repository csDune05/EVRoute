package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.domain.enums.ServicePriceType;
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
import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "service_prices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServicePriceJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "station_service_id", nullable = false)
    private UUID stationServiceId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "price_type", nullable = false, columnDefinition = "price_type")
    private ServicePriceType priceType;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "bpchar(3)")
    private String currency;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static ServicePriceJpaEntity create(
            UUID id,
            UUID stationServiceId,
            ServicePriceType priceType,
            BigDecimal amount,
            String currency,
            LocalTime startTime,
            LocalTime endTime,
            String description,
            Instant now
    ) {
        ServicePriceJpaEntity entity = new ServicePriceJpaEntity();
        entity.id = id;
        entity.stationServiceId = stationServiceId;
        entity.priceType = priceType;
        entity.amount = amount;
        entity.currency = currency;
        entity.startTime = startTime;
        entity.endTime = endTime;
        entity.description = description;
        entity.updatedAt = now;

        return entity;
    }
}

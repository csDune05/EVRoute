package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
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

import java.time.LocalTime;
import java.util.UUID;

@Entity
@Table(name = "station_opening_periods")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StationOpeningPeriodJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "day_of_week", nullable = false, columnDefinition = "day_of_week")
    private DayOfWeekCode dayOfWeek;

    @Column(name = "period_no", nullable = false)
    private Short periodNo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "period_type", nullable = false, columnDefinition = "opening_period_type")
    private OpeningPeriodType periodType;

    @Column(name = "opens_at")
    private LocalTime opensAt;

    @Column(name = "closes_at")
    private LocalTime closesAt;

    public static StationOpeningPeriodJpaEntity create(
            UUID id,
            UUID stationId,
            DayOfWeekCode dayOfWeek,
            short periodNo,
            OpeningPeriodType periodType,
            LocalTime opensAt,
            LocalTime closesAt
    ) {
        StationOpeningPeriodJpaEntity entity = new StationOpeningPeriodJpaEntity();
        entity.id = id;
        entity.stationId = stationId;
        entity.dayOfWeek = dayOfWeek;
        entity.periodNo = periodNo;
        entity.periodType = periodType;
        entity.opensAt = opensAt;
        entity.closesAt = closesAt;

        return entity;
    }
}

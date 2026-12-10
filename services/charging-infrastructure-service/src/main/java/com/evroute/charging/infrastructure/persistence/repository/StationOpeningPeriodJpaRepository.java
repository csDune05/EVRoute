package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.StationOpeningPeriodJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StationOpeningPeriodJpaRepository
        extends JpaRepository<StationOpeningPeriodJpaEntity, UUID> {

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM StationOpeningPeriodJpaEntity p WHERE p.stationId = :stationId")
    void deleteByStationId(@Param("stationId") UUID stationId);
}

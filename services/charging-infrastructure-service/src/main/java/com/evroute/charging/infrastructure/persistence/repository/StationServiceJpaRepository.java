package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.StationServiceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StationServiceJpaRepository extends JpaRepository<StationServiceJpaEntity, UUID> {

    List<StationServiceJpaEntity> findByStationId(UUID stationId);

    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM StationServiceJpaEntity s WHERE s.stationId = :stationId")
    void deleteByStationId(@Param("stationId") UUID stationId);
}

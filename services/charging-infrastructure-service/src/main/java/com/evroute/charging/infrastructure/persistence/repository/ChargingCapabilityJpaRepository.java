package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.ChargingCapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ChargingCapabilityJpaRepository
        extends JpaRepository<ChargingCapabilityJpaEntity, UUID> {

    List<ChargingCapabilityJpaEntity> findByStationServiceIdIn(Collection<UUID> stationServiceIds);
}

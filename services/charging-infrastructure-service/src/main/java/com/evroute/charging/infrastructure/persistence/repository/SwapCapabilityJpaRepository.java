package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.SwapCapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SwapCapabilityJpaRepository extends JpaRepository<SwapCapabilityJpaEntity, UUID> {

    List<SwapCapabilityJpaEntity> findByStationServiceIdIn(Collection<UUID> stationServiceIds);
}

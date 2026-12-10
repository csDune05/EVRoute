package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.ServicePriceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ServicePriceJpaRepository extends JpaRepository<ServicePriceJpaEntity, UUID> {
}

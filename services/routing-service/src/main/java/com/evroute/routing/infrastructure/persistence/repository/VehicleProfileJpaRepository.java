package com.evroute.routing.infrastructure.persistence.repository;

import com.evroute.routing.infrastructure.persistence.entity.VehicleProfileJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleProfileJpaRepository extends JpaRepository<VehicleProfileJpaEntity, Short> {

    List<VehicleProfileJpaEntity> findByActiveTrueOrderByIdAsc();

    Optional<VehicleProfileJpaEntity> findByCodeAndActiveTrue(String code);
}

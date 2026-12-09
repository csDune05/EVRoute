package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.OperatorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OperatorJpaRepository extends JpaRepository<OperatorJpaEntity, UUID> {

    List<OperatorJpaEntity> findAllByOrderByNameAsc();

    List<OperatorJpaEntity> findByNameStartingWithIgnoreCaseOrderByNameAsc(String prefix);
}

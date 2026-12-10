package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.domain.enums.DataSourceType;
import com.evroute.charging.infrastructure.persistence.entity.DataSourceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DataSourceJpaRepository extends JpaRepository<DataSourceJpaEntity, UUID> {

    Optional<DataSourceJpaEntity> findFirstBySourceTypeOrderByCreatedAtAsc(DataSourceType sourceType);
}

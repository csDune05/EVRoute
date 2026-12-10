package com.evroute.charging.infrastructure.persistence.repository;

import com.evroute.charging.infrastructure.persistence.entity.ConnectorTypeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ConnectorTypeJpaRepository extends JpaRepository<ConnectorTypeJpaEntity, Short> {

    List<ConnectorTypeJpaEntity> findAllByOrderByDisplayNameAsc();

    List<ConnectorTypeJpaEntity> findByCodeIn(Collection<String> codes);
}

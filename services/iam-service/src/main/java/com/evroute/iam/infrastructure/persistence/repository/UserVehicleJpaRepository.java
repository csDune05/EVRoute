package com.evroute.iam.infrastructure.persistence.repository;

import com.evroute.iam.infrastructure.persistence.entity.UserVehicleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserVehicleJpaRepository extends JpaRepository<UserVehicleJpaEntity, UUID> {

    List<UserVehicleJpaEntity> findByUserIdOrderByDefaultVehicleDescCreatedAtAsc(UUID userId);

    Optional<UserVehicleJpaEntity> findByIdAndUserId(UUID id, UUID userId);
}

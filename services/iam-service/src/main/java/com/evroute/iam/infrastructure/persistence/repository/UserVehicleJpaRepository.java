package com.evroute.iam.infrastructure.persistence.repository;

import com.evroute.iam.infrastructure.persistence.entity.UserVehicleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserVehicleJpaRepository extends JpaRepository<UserVehicleJpaEntity, UUID> {

    List<UserVehicleJpaEntity> findByUserIdOrderByDefaultVehicleDescCreatedAtAsc(UUID userId);

    Optional<UserVehicleJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserVehicleJpaEntity v
            SET v.defaultVehicle = false
            WHERE v.userId = :userId
              AND v.defaultVehicle = true
            """)
    int clearDefaultByUserId(@Param("userId") UUID userId);
}

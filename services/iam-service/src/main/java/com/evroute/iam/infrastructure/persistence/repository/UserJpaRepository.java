package com.evroute.iam.infrastructure.persistence.repository;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.infrastructure.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, UUID> {

    boolean existsByEmail(String email);

    boolean existsByRole(UserRole role);

    Optional<UserJpaEntity> findByEmail(String email);
}

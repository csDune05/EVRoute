package com.evroute.iam.infrastructure.persistence.repository;

import com.evroute.iam.infrastructure.persistence.entity.UserFavoriteStationId;
import com.evroute.iam.infrastructure.persistence.entity.UserFavoriteStationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserFavoriteStationJpaRepository
        extends JpaRepository<UserFavoriteStationJpaEntity, UserFavoriteStationId> {

    List<UserFavoriteStationJpaEntity> findByIdUserIdOrderByCreatedAtDesc(UUID userId);
}

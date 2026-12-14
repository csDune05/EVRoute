package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.port.out.FavoriteStationPort;
import com.evroute.iam.infrastructure.persistence.entity.UserFavoriteStationId;
import com.evroute.iam.infrastructure.persistence.entity.UserFavoriteStationJpaEntity;
import com.evroute.iam.infrastructure.persistence.repository.UserFavoriteStationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class FavoriteStationPersistenceAdapter implements FavoriteStationPort {

    private final UserFavoriteStationJpaRepository favoriteStationJpaRepository;

    @Override
    public List<FavoriteStation> findAllByUserId(UUID userId) {
        return favoriteStationJpaRepository.findByIdUserIdOrderByCreatedAtDesc(userId).stream()
                .map(UserFavoriteStationJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<FavoriteStation> findByUserIdAndStationId(UUID userId, UUID stationId) {
        return favoriteStationJpaRepository.findById(new UserFavoriteStationId(userId, stationId))
                .map(UserFavoriteStationJpaEntity::toDomain);
    }

    @Override
    public FavoriteStation save(FavoriteStation favorite) {
        UserFavoriteStationJpaEntity saved = favoriteStationJpaRepository.save(
                UserFavoriteStationJpaEntity.fromDomain(favorite)
        );

        return saved.toDomain();
    }

    @Override
    public void deleteByUserIdAndStationId(UUID userId, UUID stationId) {
        UserFavoriteStationId id = new UserFavoriteStationId(userId, stationId);
        if (favoriteStationJpaRepository.existsById(id)) {
            favoriteStationJpaRepository.deleteById(id);
        }
    }
}

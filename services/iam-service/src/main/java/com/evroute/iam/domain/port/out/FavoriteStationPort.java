package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.model.entity.FavoriteStation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FavoriteStationPort {

    List<FavoriteStation> findAllByUserId(UUID userId);

    Optional<FavoriteStation> findByUserIdAndStationId(UUID userId, UUID stationId);

    FavoriteStation save(FavoriteStation favorite);

    void deleteByUserIdAndStationId(UUID userId, UUID stationId);
}

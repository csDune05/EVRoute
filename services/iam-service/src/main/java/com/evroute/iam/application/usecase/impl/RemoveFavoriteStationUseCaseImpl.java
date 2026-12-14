package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.RemoveFavoriteStationUseCase;
import com.evroute.iam.domain.port.out.FavoriteStationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RemoveFavoriteStationUseCaseImpl implements RemoveFavoriteStationUseCase {

    private final FavoriteStationPort favoriteStationPort;

    @Override
    @Transactional
    public void execute(UUID userId, UUID stationId) {
        favoriteStationPort.deleteByUserIdAndStationId(userId, stationId);
    }
}

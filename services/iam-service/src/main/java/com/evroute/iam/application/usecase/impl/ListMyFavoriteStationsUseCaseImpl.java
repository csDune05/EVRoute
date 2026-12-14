package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.ListMyFavoriteStationsUseCase;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.port.out.FavoriteStationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ListMyFavoriteStationsUseCaseImpl implements ListMyFavoriteStationsUseCase {

    private final FavoriteStationPort favoriteStationPort;

    @Override
    @Transactional(readOnly = true)
    public List<FavoriteStation> execute(UUID userId) {
        return favoriteStationPort.findAllByUserId(userId);
    }
}

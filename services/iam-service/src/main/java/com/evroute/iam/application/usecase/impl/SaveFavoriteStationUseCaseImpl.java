package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.SaveFavoriteStationCommand;
import com.evroute.iam.application.usecase.SaveFavoriteStationUseCase;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.port.out.FavoriteStationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SaveFavoriteStationUseCaseImpl implements SaveFavoriteStationUseCase {

    private final FavoriteStationPort favoriteStationPort;
    private final Clock clock;

    @Override
    @Transactional
    public FavoriteStation execute(SaveFavoriteStationCommand command) {
        Instant createdAt = favoriteStationPort.findByUserIdAndStationId(command.userId(), command.stationId())
                .map(FavoriteStation::createdAt)
                .orElseGet(() -> Instant.now(clock));

        FavoriteStation favorite = new FavoriteStation(
                command.userId(),
                command.stationId(),
                command.note(),
                createdAt
        );

        return favoriteStationPort.save(favorite);
    }
}

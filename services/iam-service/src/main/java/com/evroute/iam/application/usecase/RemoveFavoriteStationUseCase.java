package com.evroute.iam.application.usecase;

import java.util.UUID;

public interface RemoveFavoriteStationUseCase {

    void execute(UUID userId, UUID stationId);
}

package com.evroute.charging.application.usecase;

import java.util.UUID;

public interface DeactivateStationUseCase {

    void execute(UUID stationId);
}

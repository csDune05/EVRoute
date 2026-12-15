package com.evroute.charging.application.usecase;

import java.util.UUID;

public interface DeleteStationImageUseCase {

    void execute(UUID stationId);
}

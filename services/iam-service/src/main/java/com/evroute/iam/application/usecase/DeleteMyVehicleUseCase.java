package com.evroute.iam.application.usecase;

import java.util.UUID;

public interface DeleteMyVehicleUseCase {

    void execute(UUID userId, UUID vehicleId);
}

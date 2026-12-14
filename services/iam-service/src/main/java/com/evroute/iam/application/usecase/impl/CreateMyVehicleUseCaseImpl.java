package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.UpsertUserVehicleCommand;
import com.evroute.iam.application.usecase.CreateMyVehicleUseCase;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateMyVehicleUseCaseImpl implements CreateMyVehicleUseCase {

    private final UserVehiclePort userVehiclePort;
    private final Clock clock;

    @Override
    @Transactional
    public UserVehicle execute(UpsertUserVehicleCommand command) {
        Instant now = Instant.now(clock);
        UserVehicle newVehicle = new UserVehicle(
                UUID.randomUUID(),
                command.userId(),
                command.nickname(),
                command.vehicleProfileCode(),
                command.batteryCapacityKwh(),
                command.consumptionKwhPer100km(),
                command.preferredConnectorCode(),
                command.isDefault(),
                now,
                now
        );

        if (newVehicle.isDefault()) {
            userVehiclePort.clearDefaultByUserId(command.userId());
        }

        return userVehiclePort.save(newVehicle);
    }
}

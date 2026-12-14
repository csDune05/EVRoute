package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.UpsertUserVehicleCommand;
import com.evroute.iam.application.usecase.UpdateMyVehicleUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UpdateMyVehicleUseCaseImpl implements UpdateMyVehicleUseCase {

    private final UserVehiclePort userVehiclePort;
    private final Clock clock;

    @Override
    @Transactional
    public UserVehicle execute(UpsertUserVehicleCommand command) {
        UserVehicle existing = userVehiclePort.findByIdAndUserId(command.vehicleId(), command.userId())
                .orElseThrow(() -> new DomainException(IamErrorCode.VEHICLE_NOT_FOUND));

        Instant now = Instant.now(clock);
        UserVehicle updated = new UserVehicle(
                existing.id(),
                existing.userId(),
                command.nickname(),
                command.vehicleProfileCode(),
                command.batteryCapacityKwh(),
                command.consumptionKwhPer100km(),
                command.preferredConnectorCode(),
                command.isDefault(),
                existing.createdAt(),
                now
        );

        if (updated.isDefault() && !existing.isDefault()) {
            userVehiclePort.clearDefaultByUserId(command.userId());
        }

        return userVehiclePort.save(updated);
    }
}

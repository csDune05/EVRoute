package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.DeleteMyVehicleUseCase;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeleteMyVehicleUseCaseImpl implements DeleteMyVehicleUseCase {

    private final UserVehiclePort userVehiclePort;

    @Override
    @Transactional
    public void execute(UUID userId, UUID vehicleId) {
        userVehiclePort.findByIdAndUserId(vehicleId, userId)
                .orElseThrow(() -> new DomainException(IamErrorCode.VEHICLE_NOT_FOUND));

        userVehiclePort.deleteByIdAndUserId(vehicleId, userId);
    }
}

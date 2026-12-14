package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.usecase.ListMyVehiclesUseCase;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ListMyVehiclesUseCaseImpl implements ListMyVehiclesUseCase {

    private final UserVehiclePort userVehiclePort;

    @Override
    @Transactional(readOnly = true)
    public List<UserVehicle> execute(UUID userId) {
        return userVehiclePort.findAllByUserId(userId);
    }
}

package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.usecase.ListVehicleProfilesUseCase;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListVehicleProfilesUseCaseImpl implements ListVehicleProfilesUseCase {

    private final VehicleProfileQueryPort vehicleProfileQueryPort;

    @Override
    @Transactional(readOnly = true)
    public List<VehicleProfile> execute() {
        return vehicleProfileQueryPort.findActiveProfiles();
    }
}

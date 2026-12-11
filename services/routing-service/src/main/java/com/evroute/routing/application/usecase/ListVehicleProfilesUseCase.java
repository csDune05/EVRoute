package com.evroute.routing.application.usecase;

import com.evroute.routing.domain.model.entity.VehicleProfile;

import java.util.List;

public interface ListVehicleProfilesUseCase {

    List<VehicleProfile> execute();
}

package com.evroute.routing.domain.port.out;

import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;

import java.util.List;
import java.util.Optional;

public interface VehicleProfileQueryPort {

    List<VehicleProfile> findActiveProfiles();

    Optional<VehicleProfile> findActiveByCode(VehicleProfileCode code);
}

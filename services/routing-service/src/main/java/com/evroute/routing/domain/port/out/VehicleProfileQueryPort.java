package com.evroute.routing.domain.port.out;

import com.evroute.routing.domain.model.entity.VehicleProfile;

import java.util.List;

public interface VehicleProfileQueryPort {

    List<VehicleProfile> findActiveProfiles();
}

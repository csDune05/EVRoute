package com.evroute.routing.presentation.rest.mapper;

import com.evroute.routing.application.dto.HealthStatusResult;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.presentation.rest.dto.response.HealthResponse;
import com.evroute.routing.presentation.rest.dto.response.VehicleProfileResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RoutingReferenceRestMapper {

    public HealthResponse toHealthResponse(HealthStatusResult result) {
        return new HealthResponse(result.status(), result.service(), result.timestamp());
    }

    public VehicleProfileResponse toVehicleProfileResponse(VehicleProfile profile) {
        return new VehicleProfileResponse(
                profile.id(),
                profile.code(),
                profile.name(),
                profile.active()
        );
    }

    public List<VehicleProfileResponse> toVehicleProfileResponses(List<VehicleProfile> profiles) {
        return profiles.stream()
                .map(this::toVehicleProfileResponse)
                .toList();
    }
}

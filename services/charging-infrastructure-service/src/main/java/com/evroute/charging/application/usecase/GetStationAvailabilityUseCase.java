package com.evroute.charging.application.usecase;

import com.evroute.charging.domain.model.projection.availability.StationAvailability;

import java.util.UUID;

public interface GetStationAvailabilityUseCase {

    StationAvailability execute(UUID stationId);
}

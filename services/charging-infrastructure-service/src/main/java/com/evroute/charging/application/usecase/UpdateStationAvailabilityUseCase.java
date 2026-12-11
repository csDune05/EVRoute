package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.UpdateStationAvailabilityCommand;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;

public interface UpdateStationAvailabilityUseCase {

    StationAvailability execute(UpdateStationAvailabilityCommand command);
}

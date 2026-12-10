package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.domain.model.projection.StationDetail;

public interface CreateStationUseCase {

    StationDetail execute(CreateStationCommand command);
}

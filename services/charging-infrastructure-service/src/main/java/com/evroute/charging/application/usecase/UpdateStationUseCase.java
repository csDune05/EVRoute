package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.domain.model.projection.StationDetail;

public interface UpdateStationUseCase {

    StationDetail execute(UpdateStationCommand command);
}

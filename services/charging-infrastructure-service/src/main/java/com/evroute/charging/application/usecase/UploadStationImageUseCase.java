package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.UploadStationImageCommand;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;

public interface UploadStationImageUseCase {

    StationImageSnapshot execute(UploadStationImageCommand command);
}

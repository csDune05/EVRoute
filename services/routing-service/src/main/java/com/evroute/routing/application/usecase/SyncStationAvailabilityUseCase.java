package com.evroute.routing.application.usecase;

import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;

public interface SyncStationAvailabilityUseCase {

    StationSyncOutcome execute(StationAvailabilitySyncPayload payload);
}

package com.evroute.routing.application.usecase;

import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;

public interface SyncStationProfileUseCase {

    StationSyncOutcome execute(StationProfileSyncPayload payload);
}

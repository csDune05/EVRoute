package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.PublishStationsSnapshotCommand;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;

public interface PublishStationsSnapshotUseCase {

    StationSnapshotSyncResult execute(PublishStationsSnapshotCommand command);
}

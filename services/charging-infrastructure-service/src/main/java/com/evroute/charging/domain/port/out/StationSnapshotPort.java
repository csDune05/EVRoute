package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.StationSnapshotBatchItem;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface StationSnapshotPort {

    List<UUID> findStationIdsPage(Set<StationStatus> statuses, UUID afterStationId, int batchSize);

    List<StationSnapshotBatchItem> loadStationSnapshots(
            List<UUID> stationIds,
            boolean includeAvailability,
            Instant evaluationTime
    );
}

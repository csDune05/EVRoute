package com.evroute.routing.domain.port.out;

import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationGraphSnap;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface StationReadModelSyncPort {

    Optional<StationSyncState> findSyncState(UUID stationId);

    boolean upsertStationProfile(StationProfileSyncPayload payload, StationGraphSnap snap, Instant now);

    boolean upsertStationAvailability(StationAvailabilitySyncPayload payload, Instant now);
}

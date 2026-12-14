package com.evroute.routing.infrastructure.persistence.adapter;

import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationGraphSnap;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import com.evroute.routing.domain.port.out.StationReadModelSyncPort;
import com.evroute.routing.infrastructure.persistence.query.StationReadModelSyncQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StationReadModelSyncAdapter implements StationReadModelSyncPort {

    private final StationReadModelSyncQuery stationReadModelSyncQuery;

    @Override
    public Optional<StationSyncState> findSyncState(UUID stationId) {
        return stationReadModelSyncQuery.findSyncState(stationId);
    }

    @Override
    public boolean upsertStationProfile(StationProfileSyncPayload payload, StationGraphSnap snap, Instant now) {
        return stationReadModelSyncQuery.upsertStationProfile(payload, snap, now);
    }

    @Override
    public boolean upsertStationAvailability(StationAvailabilitySyncPayload payload, Instant now) {
        return stationReadModelSyncQuery.upsertStationAvailability(payload, now);
    }
}

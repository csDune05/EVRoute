package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.usecase.SyncStationProfileUseCase;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.StationGraphSnap;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelSyncPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SyncStationProfileUseCaseImpl implements SyncStationProfileUseCase {

    private final StationReadModelSyncPort stationReadModelSyncPort;
    private final VehicleProfileQueryPort vehicleProfileQueryPort;
    private final RoadGraphPort roadGraphPort;
    private final RoutingGraphConfig graphConfig;
    private final Clock clock;

    @Override
    @Transactional
    public StationSyncOutcome execute(StationProfileSyncPayload payload) {
        Optional<StationSyncState> existingOpt = stationReadModelSyncPort.findSyncState(payload.stationId());
        if (existingOpt.isPresent()) {
            StationSyncState existing = existingOpt.get();
            if (payload.eventId().equals(existing.lastProfileEventId())) {
                return StationSyncOutcome.SKIPPED_DUPLICATE;
            }
            if (existing.profileOccurredAt() != null && payload.occurredAt().isBefore(existing.profileOccurredAt())) {
                return StationSyncOutcome.SKIPPED_STALE;
            }
        }

        Instant now = Instant.now(clock);
        StationGraphSnap snap = resolveGraphSnap(payload.location(), existingOpt.orElse(null), now);
        boolean applied = stationReadModelSyncPort.upsertStationProfile(payload, snap, now);

        return applied ? StationSyncOutcome.APPLIED : StationSyncOutcome.SKIPPED_STALE;
    }

    private StationGraphSnap resolveGraphSnap(GeoPoint location, StationSyncState existing, Instant now) {
        if (location == null) {
            return StationGraphSnap.empty();
        }
        if (existing != null
                && existing.profileSynced()
                && existing.snappedAt() != null
                && existing.hasSameCoordinates(location)) {
            return existing.toExistingSnap();
        }

        Map<VehicleProfileCode, Short> profileIds = loadActiveProfileIds();
        Optional<SnappedPoint> carSnap = snapIfProfilePresent(location, profileIds.get(VehicleProfileCode.CAR));
        Optional<SnappedPoint> motorcycleSnap = snapIfProfilePresent(
                location,
                profileIds.get(VehicleProfileCode.MOTORCYCLE)
        );

        return new StationGraphSnap(
                carSnap.map(SnappedPoint::nodeId).orElse(null),
                carSnap.map(SnappedPoint::snapDistanceMeters).orElse(null),
                motorcycleSnap.map(SnappedPoint::nodeId).orElse(null),
                motorcycleSnap.map(SnappedPoint::snapDistanceMeters).orElse(null),
                now
        );
    }

    private Map<VehicleProfileCode, Short> loadActiveProfileIds() {
        Map<VehicleProfileCode, Short> map = new EnumMap<>(VehicleProfileCode.class);
        for (VehicleProfile profile : vehicleProfileQueryPort.findActiveProfiles()) {
            map.put(profile.code(), profile.id());
        }

        return map;
    }

    private Optional<SnappedPoint> snapIfProfilePresent(GeoPoint location, Short vehicleProfileId) {
        if (vehicleProfileId == null) {
            return Optional.empty();
        }

        return roadGraphPort.snapToMainComponent(location, vehicleProfileId, graphConfig.snapMaxDistanceMeters());
    }
}

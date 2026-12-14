package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.usecase.SyncStationAvailabilityUseCase;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.port.out.StationReadModelSyncPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SyncStationAvailabilityUseCaseImpl implements SyncStationAvailabilityUseCase {

    private final StationReadModelSyncPort stationReadModelSyncPort;
    private final Clock clock;

    @Override
    @Transactional
    public StationSyncOutcome execute(StationAvailabilitySyncPayload payload) {
        Optional<StationSyncState> existingOpt = stationReadModelSyncPort.findSyncState(payload.stationId());
        if (existingOpt.isPresent()) {
            StationSyncState existing = existingOpt.get();
            if (payload.eventId().equals(existing.lastAvailabilityEventId())) {
                return StationSyncOutcome.SKIPPED_DUPLICATE;
            }
            if (existing.availabilityOccurredAt() != null
                    && payload.occurredAt().isBefore(existing.availabilityOccurredAt())) {
                return StationSyncOutcome.SKIPPED_STALE;
            }
        }

        boolean applied = stationReadModelSyncPort.upsertStationAvailability(payload, Instant.now(clock));

        return applied ? StationSyncOutcome.APPLIED : StationSyncOutcome.SKIPPED_STALE;
    }
}

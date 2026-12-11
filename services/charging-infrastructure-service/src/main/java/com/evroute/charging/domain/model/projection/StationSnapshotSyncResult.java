package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.enums.OutboxDeliveryMode;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record StationSnapshotSyncResult(
        UUID syncId,
        long stationsEnqueued,
        long profileEventsEnqueued,
        long availabilityEventsEnqueued,
        OutboxDeliveryMode outboxDeliveryMode,
        Instant requestedAt
) {

    public StationSnapshotSyncResult {
        Objects.requireNonNull(syncId, "syncId must not be null");
        Objects.requireNonNull(outboxDeliveryMode, "outboxDeliveryMode must not be null");
        Objects.requireNonNull(requestedAt, "requestedAt must not be null");
    }
}

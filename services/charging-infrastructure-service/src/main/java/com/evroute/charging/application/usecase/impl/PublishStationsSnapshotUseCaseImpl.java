package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.PublishStationsSnapshotCommand;
import com.evroute.charging.application.usecase.PublishStationsSnapshotUseCase;
import com.evroute.charging.domain.enums.OutboxDeliveryMode;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.model.projection.StationSnapshotBatchItem;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.domain.port.out.StationSnapshotPort;
import com.evroute.charging.domain.service.StationEventFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PublishStationsSnapshotUseCaseImpl implements PublishStationsSnapshotUseCase {

    private final StationSnapshotPort stationSnapshotPort;
    private final StationEventFactory stationEventFactory;
    private final StationEventPublisherPort stationEventPublisherPort;
    private final Clock clock;

    @Override
    @Transactional
    public StationSnapshotSyncResult execute(PublishStationsSnapshotCommand command) {
        PublishStationsSnapshotCommand effective = command != null
                ? command
                : PublishStationsSnapshotCommand.defaults();

        UUID syncId = UUID.randomUUID();
        Instant requestedAt = Instant.now(clock);
        UUID cursorStationId = null;
        long stationsEnqueued = 0L;
        long profileEventsEnqueued = 0L;
        long availabilityEventsEnqueued = 0L;

        while (true) {
            List<UUID> batchIds = stationSnapshotPort.findStationIdsPage(
                    effective.statuses(),
                    cursorStationId,
                    effective.batchSize()
            );

            if (batchIds.isEmpty()) {
                break;
            }

            List<StationSnapshotBatchItem> snapshots = stationSnapshotPort.loadStationSnapshots(
                    batchIds,
                    effective.includeAvailability(),
                    requestedAt
            );

            List<StationProfileChangedEvent> profileEvents = new ArrayList<>(snapshots.size());

            List<StationAvailabilityChangedEvent> availabilityEvents = effective.includeAvailability()
                    ? new ArrayList<>(snapshots.size())
                    : List.of();

            for (StationSnapshotBatchItem item : snapshots) {
                profileEvents.add(stationEventFactory.buildProfileChangedEvent(
                        item.detail(),
                        item.coordinateConfidenceLow(),
                        StationProfileEventSourceAction.SNAPSHOT_SYNC,
                        requestedAt
                ));

                if (effective.includeAvailability() && item.availability() != null) {
                    availabilityEvents.add(stationEventFactory.buildAvailabilityChangedEvent(
                            item.availability(),
                            StationAvailabilityEventSourceAction.SNAPSHOT_SYNC,
                            requestedAt
                    ));
                }
            }

            stationEventPublisherPort.publishStationProfileChangedBatch(profileEvents);

            if (!availabilityEvents.isEmpty()) {
                stationEventPublisherPort.publishStationAvailabilityChangedBatch(availabilityEvents);
            }

            stationsEnqueued += snapshots.size();
            profileEventsEnqueued += profileEvents.size();
            availabilityEventsEnqueued += availabilityEvents.size();
            cursorStationId = batchIds.getLast();
        }

        return new StationSnapshotSyncResult(
                syncId,
                stationsEnqueued,
                profileEventsEnqueued,
                availabilityEventsEnqueued,
                OutboxDeliveryMode.TRANSACTIONAL_OUTBOX,
                requestedAt
        );
    }
}

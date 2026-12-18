package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.PublishStationsSnapshotCommand;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.OutboxDeliveryMode;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSnapshotBatchItem;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.domain.port.out.StationSnapshotPort;
import com.evroute.charging.domain.service.StationEventFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublishStationsSnapshotUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private StationSnapshotPort stationSnapshotPort;

    @Mock
    private StationEventPublisherPort stationEventPublisherPort;

    @Captor
    private ArgumentCaptor<List<StationProfileChangedEvent>> profileBatchCaptor;

    @Captor
    private ArgumentCaptor<List<StationAvailabilityChangedEvent>> availabilityBatchCaptor;

    private PublishStationsSnapshotUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new PublishStationsSnapshotUseCaseImpl(
                stationSnapshotPort,
                new StationEventFactory(),
                stationEventPublisherPort,
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldPaginateKeysetBatchesAndEnqueueProfileAndAvailabilityEvents() {
        UUID firstId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        StationSnapshotBatchItem firstItem = sampleBatchItem(firstId, true);
        StationSnapshotBatchItem secondItem = sampleBatchItem(secondId, true);

        when(stationSnapshotPort.findStationIdsPage(Set.of(), null, 50)).thenReturn(List.of(firstId));
        when(stationSnapshotPort.findStationIdsPage(Set.of(), firstId, 50)).thenReturn(List.of(secondId));
        when(stationSnapshotPort.findStationIdsPage(Set.of(), secondId, 50)).thenReturn(List.of());
        when(stationSnapshotPort.loadStationSnapshots(List.of(firstId), true, NOW)).thenReturn(List.of(firstItem));
        when(stationSnapshotPort.loadStationSnapshots(List.of(secondId), true, NOW)).thenReturn(List.of(secondItem));

        StationSnapshotSyncResult result = useCase.execute(new PublishStationsSnapshotCommand(Set.of(), true, 50));

        assertThat(result.stationsEnqueued()).isEqualTo(2L);
        assertThat(result.profileEventsEnqueued()).isEqualTo(2L);
        assertThat(result.availabilityEventsEnqueued()).isEqualTo(2L);
        assertThat(result.outboxDeliveryMode()).isEqualTo(OutboxDeliveryMode.TRANSACTIONAL_OUTBOX);
        assertThat(result.requestedAt()).isEqualTo(NOW);

        verify(stationEventPublisherPort, times(2)).publishStationProfileChangedBatch(profileBatchCaptor.capture());
        verify(stationEventPublisherPort, times(2))
                .publishStationAvailabilityChangedBatch(availabilityBatchCaptor.capture());

        assertThat(profileBatchCaptor.getAllValues().getFirst().getFirst().sourceAction())
                .isEqualTo(StationProfileEventSourceAction.SNAPSHOT_SYNC);
        assertThat(availabilityBatchCaptor.getAllValues().getFirst().getFirst().sourceAction())
                .isEqualTo(StationAvailabilityEventSourceAction.SNAPSHOT_SYNC);
    }

    @Test
    void execute_shouldSkipAvailabilityEventsWhenIncludeAvailabilityIsFalse() {
        UUID stationId = UUID.fromString("00000000-0000-0000-0000-000000000010");
        StationSnapshotBatchItem item = sampleBatchItem(stationId, false);

        when(stationSnapshotPort.findStationIdsPage(Set.of(StationStatus.ACTIVE), null, 200))
                .thenReturn(List.of(stationId));
        when(stationSnapshotPort.findStationIdsPage(Set.of(StationStatus.ACTIVE), stationId, 200))
                .thenReturn(List.of());
        when(stationSnapshotPort.loadStationSnapshots(List.of(stationId), false, NOW)).thenReturn(List.of(item));

        StationSnapshotSyncResult result = useCase.execute(
                new PublishStationsSnapshotCommand(Set.of(StationStatus.ACTIVE), false, 200)
        );

        assertThat(result.stationsEnqueued()).isEqualTo(1L);
        assertThat(result.profileEventsEnqueued()).isEqualTo(1L);
        assertThat(result.availabilityEventsEnqueued()).isZero();
        verify(stationEventPublisherPort, never()).publishStationAvailabilityChangedBatch(anyList());
    }

    @Test
    void command_shouldRejectBatchSizeOutsideAllowedRange() {
        assertThatThrownBy(() -> new PublishStationsSnapshotCommand(Set.of(), true, 10))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));

        assertThatThrownBy(() -> new PublishStationsSnapshotCommand(Set.of(), true, 501))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    private static StationSnapshotBatchItem sampleBatchItem(UUID stationId, boolean includeAvailability) {
        StationSummary summary = new StationSummary(
                stationId,
                "Trạm mẫu",
                "Số 1 Lê Đức Thọ, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(),
                List.of(),
                new BigDecimal("60"),
                OpeningStatus.UNKNOWN,
                List.of(),
                null,
                null,
                null,
                NOW
        );
        StationDetail detail = new StationDetail(summary, false, List.of(), List.of(), NOW);
        StationAvailability availability = includeAvailability
                ? new StationAvailability(stationId, StationStatus.ACTIVE, AvailabilityState.UNKNOWN, List.of(), NOW)
                : null;

        return new StationSnapshotBatchItem(detail, availability, false);
    }
}

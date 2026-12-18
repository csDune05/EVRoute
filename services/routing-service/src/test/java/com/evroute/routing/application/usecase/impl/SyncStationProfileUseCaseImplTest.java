package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.StationStatus;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncStationProfileUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);
    private static final GeoPoint MY_DINH = new GeoPoint(21.020500, 105.764000);
    private static final List<VehicleProfile> ACTIVE_PROFILES = List.of(
            new VehicleProfile((short) 1, VehicleProfileCode.CAR, "Ô tô", true),
            new VehicleProfile((short) 2, VehicleProfileCode.MOTORCYCLE, "Xe máy", true)
    );

    @Mock
    private StationReadModelSyncPort syncPort;

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Mock
    private RoadGraphPort roadGraphPort;

    private SyncStationProfileUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        RoutingGraphConfig config = new RoutingGraphConfig(2000.0, 0.015, 0.04);
        useCase = new SyncStationProfileUseCaseImpl(syncPort, vehicleProfileQueryPort, roadGraphPort, config, FIXED_CLOCK);
    }

    @Test
    void execute_shouldPreSnapCarAndMotorcycleAndUpsert_whenStationIsNew() {
        UUID stationId = UUID.randomUUID();
        StationProfileSyncPayload payload = buildPayload(UUID.randomUUID(), NOW, stationId, HOAN_KIEM);

        when(syncPort.findSyncState(stationId)).thenReturn(Optional.empty());
        when(vehicleProfileQueryPort.findActiveProfiles()).thenReturn(ACTIVE_PROFILES);
        when(roadGraphPort.snapToMainComponent(HOAN_KIEM, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(HOAN_KIEM, HOAN_KIEM, 522868L, 30.4)));
        when(roadGraphPort.snapToMainComponent(HOAN_KIEM, (short) 2, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(HOAN_KIEM, HOAN_KIEM, 522870L, 18.2)));
        when(syncPort.upsertStationProfile(eq(payload), any(StationGraphSnap.class), eq(NOW))).thenReturn(true);

        StationSyncOutcome outcome = useCase.execute(payload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.APPLIED);

        ArgumentCaptor<StationGraphSnap> snapCaptor = ArgumentCaptor.forClass(StationGraphSnap.class);
        verify(syncPort).upsertStationProfile(eq(payload), snapCaptor.capture(), eq(NOW));
        assertThat(snapCaptor.getValue().carNodeId()).isEqualTo(522868L);
        assertThat(snapCaptor.getValue().motorcycleNodeId()).isEqualTo(522870L);
        assertThat(snapCaptor.getValue().snappedAt()).isEqualTo(NOW);
    }

    @Test
    void execute_shouldSkipDuplicateEventWithoutSnappingOrWriting() {
        UUID stationId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        StationProfileSyncPayload payload = buildPayload(eventId, NOW, stationId, HOAN_KIEM);
        StationSyncState existing = new StationSyncState(
                stationId, true, HOAN_KIEM.latitude(), HOAN_KIEM.longitude(),
                522868L, 30.4, 522870L, 18.2, NOW.minusSeconds(60),
                eventId, NOW, null, null
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));

        StationSyncOutcome outcome = useCase.execute(payload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.SKIPPED_DUPLICATE);
        verifyNoInteractions(vehicleProfileQueryPort, roadGraphPort);
    }

    @Test
    void execute_shouldSkipStaleEvent_whenOccurredAtIsOlderThanStored() {
        UUID stationId = UUID.randomUUID();
        StationProfileSyncPayload olderPayload = buildPayload(
                UUID.randomUUID(),
                NOW.minusSeconds(120),
                stationId,
                HOAN_KIEM
        );
        StationSyncState existing = new StationSyncState(
                stationId, true, HOAN_KIEM.latitude(), HOAN_KIEM.longitude(),
                522868L, 30.4, 522870L, 18.2, NOW.minusSeconds(60),
                UUID.randomUUID(), NOW, null, null
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));

        StationSyncOutcome outcome = useCase.execute(olderPayload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.SKIPPED_STALE);
        verifyNoInteractions(vehicleProfileQueryPort, roadGraphPort);
    }

    @Test
    void execute_shouldReuseExistingSnap_whenCoordinatesDidNotChange() {
        UUID stationId = UUID.randomUUID();
        Instant previousSnapTime = NOW.minusSeconds(300);
        StationProfileSyncPayload payload = buildPayload(UUID.randomUUID(), NOW, stationId, HOAN_KIEM);
        StationSyncState existing = new StationSyncState(
                stationId, true, HOAN_KIEM.latitude(), HOAN_KIEM.longitude(),
                522868L, 30.4, 522870L, 18.2, previousSnapTime,
                UUID.randomUUID(), NOW.minusSeconds(60), null, null
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));
        when(syncPort.upsertStationProfile(eq(payload), any(StationGraphSnap.class), eq(NOW))).thenReturn(true);

        StationSyncOutcome outcome = useCase.execute(payload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.APPLIED);
        verifyNoInteractions(vehicleProfileQueryPort, roadGraphPort);

        ArgumentCaptor<StationGraphSnap> snapCaptor = ArgumentCaptor.forClass(StationGraphSnap.class);
        verify(syncPort).upsertStationProfile(eq(payload), snapCaptor.capture(), eq(NOW));
        assertThat(snapCaptor.getValue().carNodeId()).isEqualTo(522868L);
        assertThat(snapCaptor.getValue().snappedAt()).isEqualTo(previousSnapTime);
    }

    @Test
    void execute_shouldResnapCoordinates_whenStationLocationMoved() {
        UUID stationId = UUID.randomUUID();
        StationProfileSyncPayload movedPayload = buildPayload(UUID.randomUUID(), NOW, stationId, MY_DINH);
        StationSyncState existing = new StationSyncState(
                stationId, true, HOAN_KIEM.latitude(), HOAN_KIEM.longitude(),
                522868L, 30.4, 522870L, 18.2, NOW.minusSeconds(300),
                UUID.randomUUID(), NOW.minusSeconds(60), null, null
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));
        when(vehicleProfileQueryPort.findActiveProfiles()).thenReturn(ACTIVE_PROFILES);
        when(roadGraphPort.snapToMainComponent(MY_DINH, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(MY_DINH, MY_DINH, 105959L, 12.1)));
        when(roadGraphPort.snapToMainComponent(MY_DINH, (short) 2, 2000.0))
                .thenReturn(Optional.empty());
        when(syncPort.upsertStationProfile(eq(movedPayload), any(StationGraphSnap.class), eq(NOW))).thenReturn(true);

        StationSyncOutcome outcome = useCase.execute(movedPayload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.APPLIED);

        ArgumentCaptor<StationGraphSnap> snapCaptor = ArgumentCaptor.forClass(StationGraphSnap.class);
        verify(syncPort).upsertStationProfile(eq(movedPayload), snapCaptor.capture(), eq(NOW));
        assertThat(snapCaptor.getValue().carNodeId()).isEqualTo(105959L);
        assertThat(snapCaptor.getValue().motorcycleNodeId()).isNull();
    }

    private static StationProfileSyncPayload buildPayload(
            UUID eventId,
            Instant occurredAt,
            UUID stationId,
            GeoPoint location
    ) {
        return new StationProfileSyncPayload(
                eventId,
                occurredAt,
                stationId,
                "Trạm sạc Hoàn Kiếm",
                "1 Đinh Tiên Hoàng, Hoàn Kiếm, Hà Nội",
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                location,
                false,
                1,
                "Hoàn Kiếm",
                List.of("CAR_CHARGING"),
                List.of("CCS2"),
                List.of("DC"),
                new BigDecimal("120.00"),
                true,
                "[]",
                "[]",
                occurredAt
        );
    }
}

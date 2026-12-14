package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.port.out.StationReadModelSyncPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SyncStationAvailabilityUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-14T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private StationReadModelSyncPort syncPort;

    private SyncStationAvailabilityUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new SyncStationAvailabilityUseCaseImpl(syncPort, FIXED_CLOCK);
    }

    @Test
    void execute_shouldUpsertAvailability_whenEventIsNewer() {
        UUID stationId = UUID.randomUUID();
        StationAvailabilitySyncPayload payload = new StationAvailabilitySyncPayload(
                UUID.randomUUID(),
                NOW,
                stationId,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                4,
                3,
                null,
                null,
                NOW.minusSeconds(10),
                "[]"
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.empty());
        when(syncPort.upsertStationAvailability(payload, NOW)).thenReturn(true);

        StationSyncOutcome outcome = useCase.execute(payload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.APPLIED);
        verify(syncPort).upsertStationAvailability(payload, NOW);
    }

    @Test
    void execute_shouldSkipDuplicateAvailabilityEvent() {
        UUID stationId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        StationAvailabilitySyncPayload payload = new StationAvailabilitySyncPayload(
                eventId, NOW, stationId, StationStatus.ACTIVE, AvailabilityState.FULL,
                4, 0, null, null, NOW, "[]"
        );
        StationSyncState existing = new StationSyncState(
                stationId, true, 21.0285, 105.8541, 522868L, 30.0, null, null, NOW,
                UUID.randomUUID(), NOW, eventId, NOW
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));

        StationSyncOutcome outcome = useCase.execute(payload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.SKIPPED_DUPLICATE);
        verifyNoMoreInteractions(syncPort);
    }

    @Test
    void execute_shouldSkipStaleAvailabilityEvent() {
        UUID stationId = UUID.randomUUID();
        StationAvailabilitySyncPayload olderPayload = new StationAvailabilitySyncPayload(
                UUID.randomUUID(), NOW.minusSeconds(90), stationId, StationStatus.ACTIVE, AvailabilityState.AVAILABLE,
                4, 2, null, null, NOW.minusSeconds(90), "[]"
        );
        StationSyncState existing = new StationSyncState(
                stationId, true, 21.0285, 105.8541, 522868L, 30.0, null, null, NOW,
                UUID.randomUUID(), NOW, UUID.randomUUID(), NOW
        );
        when(syncPort.findSyncState(stationId)).thenReturn(Optional.of(existing));

        StationSyncOutcome outcome = useCase.execute(olderPayload);

        assertThat(outcome).isEqualTo(StationSyncOutcome.SKIPPED_STALE);
        verifyNoMoreInteractions(syncPort);
    }
}

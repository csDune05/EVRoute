package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.dto.UpdateStationAvailabilityCommand;
import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.valueobject.ChargingAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.domain.port.out.StationWritePort;
import com.evroute.charging.domain.service.StationEventFactory;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationAdminUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final UUID STATION_ID = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");
    private static final UUID OPERATOR_ID = UUID.fromString("ec6a61f3-4924-4a3d-9230-e4ea6415d979");
    private static final UUID CAPABILITY_ID = UUID.fromString("2a5c3d1e-7a4b-4b11-9d2f-10c3e4567890");

    @Mock
    private StationWritePort stationWritePort;

    @Mock
    private StationDetailPort stationDetailPort;

    @Mock
    private StationEventPublisherPort stationEventPublisherPort;

    private final StationEventFactory stationEventFactory = new StationEventFactory();

    private CreateStationUseCaseImpl createStationUseCase;
    private UpdateStationUseCaseImpl updateStationUseCase;
    private DeactivateStationUseCaseImpl deactivateStationUseCase;
    private UpdateStationAvailabilityUseCaseImpl updateStationAvailabilityUseCase;

    @BeforeEach
    void setUp() {
        createStationUseCase = new CreateStationUseCaseImpl(
                stationWritePort, stationDetailPort, stationEventFactory, stationEventPublisherPort, FIXED_CLOCK
        );
        updateStationUseCase = new UpdateStationUseCaseImpl(
                stationWritePort, stationDetailPort, stationEventFactory, stationEventPublisherPort, FIXED_CLOCK
        );
        deactivateStationUseCase = new DeactivateStationUseCaseImpl(
                stationWritePort, stationDetailPort, stationEventFactory, stationEventPublisherPort, FIXED_CLOCK
        );
        updateStationAvailabilityUseCase = new UpdateStationAvailabilityUseCaseImpl(
                stationWritePort, stationDetailPort, stationEventFactory, stationEventPublisherPort, FIXED_CLOCK
        );
    }

    @Test
    void createStation_shouldPersistPublishEventsAndReturnStationDetail() {
        StationWriteSpec spec = sampleWriteSpec();
        StationDetail expected = sampleDetail(STATION_ID, StationStatus.ACTIVE);
        StationAvailability availability = sampleAvailability(STATION_ID);
        when(stationWritePort.createStation(spec, NOW)).thenReturn(STATION_ID);
        when(stationDetailPort.findStationDetailById(STATION_ID, NOW)).thenReturn(Optional.of(expected));
        when(stationDetailPort.findStationAvailabilityById(STATION_ID, NOW)).thenReturn(Optional.of(availability));

        StationDetail result = createStationUseCase.execute(new CreateStationCommand(spec));

        assertThat(result).isEqualTo(expected);

        ArgumentCaptor<StationProfileChangedEvent> profileCaptor =
                ArgumentCaptor.forClass(StationProfileChangedEvent.class);
        verify(stationEventPublisherPort).publishStationProfileChanged(profileCaptor.capture());
        assertThat(profileCaptor.getValue().sourceAction()).isEqualTo(StationProfileEventSourceAction.CREATED);

        ArgumentCaptor<StationAvailabilityChangedEvent> availCaptor =
                ArgumentCaptor.forClass(StationAvailabilityChangedEvent.class);
        verify(stationEventPublisherPort).publishStationAvailabilityChanged(availCaptor.capture());
        assertThat(availCaptor.getValue().sourceAction())
                .isEqualTo(StationAvailabilityEventSourceAction.AVAILABILITY_UPDATED);
    }

    @Test
    void updateStation_shouldPublishUpdatedEventAndReturnDetailWhenStationExists() {
        StationWriteSpec spec = sampleWriteSpec();
        StationDetail expected = sampleDetail(STATION_ID, StationStatus.ACTIVE);
        StationAvailability availability = sampleAvailability(STATION_ID);
        when(stationWritePort.updateStation(STATION_ID, spec, NOW)).thenReturn(true);
        when(stationDetailPort.findStationDetailById(STATION_ID, NOW)).thenReturn(Optional.of(expected));
        when(stationDetailPort.findStationAvailabilityById(STATION_ID, NOW)).thenReturn(Optional.of(availability));

        StationDetail result = updateStationUseCase.execute(new UpdateStationCommand(STATION_ID, spec));

        assertThat(result).isEqualTo(expected);

        ArgumentCaptor<StationProfileChangedEvent> profileCaptor =
                ArgumentCaptor.forClass(StationProfileChangedEvent.class);
        verify(stationEventPublisherPort).publishStationProfileChanged(profileCaptor.capture());
        assertThat(profileCaptor.getValue().sourceAction()).isEqualTo(StationProfileEventSourceAction.UPDATED);
    }

    @Test
    void updateStation_shouldThrowNotFoundWithoutPublishingWhenStationDoesNotExist() {
        StationWriteSpec spec = sampleWriteSpec();
        when(stationWritePort.updateStation(STATION_ID, spec, NOW)).thenReturn(false);

        assertThatThrownBy(() -> updateStationUseCase.execute(new UpdateStationCommand(STATION_ID, spec)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));
        verifyNoInteractions(stationEventPublisherPort);
    }

    @Test
    void deactivateStation_shouldPublishDeactivatedEventWhenStationExists() {
        StationDetail deactivatedDetail = sampleDetail(STATION_ID, StationStatus.INACTIVE);
        when(stationWritePort.deactivateStation(STATION_ID, NOW)).thenReturn(true);
        when(stationDetailPort.findStationDetailById(STATION_ID, NOW)).thenReturn(Optional.of(deactivatedDetail));
        when(stationWritePort.isCoordinateConfidenceLow(STATION_ID)).thenReturn(false);

        deactivateStationUseCase.execute(STATION_ID);

        ArgumentCaptor<StationProfileChangedEvent> captor = ArgumentCaptor.forClass(StationProfileChangedEvent.class);
        verify(stationEventPublisherPort).publishStationProfileChanged(captor.capture());
        assertThat(captor.getValue().sourceAction()).isEqualTo(StationProfileEventSourceAction.DEACTIVATED);
        assertThat(captor.getValue().status()).isEqualTo(StationStatus.INACTIVE);
    }

    @Test
    void deactivateStation_shouldThrowNotFoundWhenMissingAndInvalidRequestWhenNull() {
        when(stationWritePort.deactivateStation(STATION_ID, NOW)).thenReturn(false);

        assertThatThrownBy(() -> deactivateStationUseCase.execute(STATION_ID))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));

        assertThatThrownBy(() -> deactivateStationUseCase.execute(null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));
        verifyNoInteractions(stationEventPublisherPort);
    }

    @Test
    void updateStationAvailability_shouldUpdatePublishEventAndReturnLatestAvailability() {
        StationAvailabilityPatchSpec patch = new StationAvailabilityPatchSpec(
                NOW,
                List.of(new ChargingAvailabilityPatch(CAPABILITY_ID, 4, 2)),
                List.of()
        );
        StationAvailability expected = sampleAvailability(STATION_ID);
        when(stationWritePort.updateStationAvailability(STATION_ID, patch, NOW)).thenReturn(true);
        when(stationDetailPort.findStationAvailabilityById(STATION_ID, NOW)).thenReturn(Optional.of(expected));

        StationAvailability result = updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(STATION_ID, patch)
        );

        assertThat(result).isEqualTo(expected);

        ArgumentCaptor<StationAvailabilityChangedEvent> captor =
                ArgumentCaptor.forClass(StationAvailabilityChangedEvent.class);
        verify(stationEventPublisherPort).publishStationAvailabilityChanged(captor.capture());
        assertThat(captor.getValue().stationId()).isEqualTo(STATION_ID);
        assertThat(captor.getValue().sourceAction())
                .isEqualTo(StationAvailabilityEventSourceAction.AVAILABILITY_UPDATED);
    }

    @Test
    void updateStationAvailability_shouldThrowNotFoundWhenStationMissing() {
        StationAvailabilityPatchSpec patch = new StationAvailabilityPatchSpec(
                NOW,
                List.of(new ChargingAvailabilityPatch(CAPABILITY_ID, 4, 2)),
                List.of()
        );
        when(stationWritePort.updateStationAvailability(STATION_ID, patch, NOW)).thenReturn(false);

        assertThatThrownBy(() -> updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(STATION_ID, patch)
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));
        verifyNoInteractions(stationEventPublisherPort);
    }

    private static StationWriteSpec sampleWriteSpec() {
        return new StationWriteSpec(
                "Trạm sạc nhanh Mỹ Đình",
                "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                9,
                null,
                "Asia/Ho_Chi_Minh",
                "1900232389",
                null,
                StationStatus.ACTIVE,
                true,
                null,
                null,
                List.of(),
                List.of(new StationServiceWriteSpec(
                        OPERATOR_ID,
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        List.of(new ChargingCapabilityWriteSpec(
                                "CCS2", ChargingCurrentType.DC, new BigDecimal("60"), 2, 2, 4, 4, 3, null, null
                        )),
                        List.of(),
                        List.of()
                ))
        );
    }

    private static StationDetail sampleDetail(UUID stationId, StationStatus status) {
        StationSummary summary = new StationSummary(
                stationId,
                "Trạm sạc nhanh Mỹ Đình",
                "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                "Asia/Ho_Chi_Minh",
                status,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(),
                List.of(),
                new BigDecimal("60"),
                OpeningStatus.UNKNOWN,
                List.of(),
                "1900232389",
                null,
                null,
                NOW
        );

        return new StationDetail(summary, false, List.of(), List.of(), NOW);
    }

    private static StationAvailability sampleAvailability(UUID stationId) {
        return new StationAvailability(
                stationId,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                List.of(),
                NOW
        );
    }
}

package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.port.out.StationDetailPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class StationDetailUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-08T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

    @Mock
    private StationDetailPort stationDetailPort;

    @Test
    void getStationDetail_shouldDelegateWithClockInstant_whenStationExists() {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        StationDetail expected = sampleStationDetail(stationId);
        when(stationDetailPort.findStationDetailById(stationId, FIXED_NOW)).thenReturn(Optional.of(expected));
        GetStationDetailUseCaseImpl useCase = new GetStationDetailUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        StationDetail actual = useCase.execute(stationId);

        assertThat(actual).isSameAs(expected);
        verify(stationDetailPort).findStationDetailById(stationId, FIXED_NOW);
    }

    @Test
    void getStationDetail_shouldThrowStationNotFound_whenPortReturnsEmpty() {
        UUID stationId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        when(stationDetailPort.findStationDetailById(stationId, FIXED_NOW)).thenReturn(Optional.empty());
        GetStationDetailUseCaseImpl useCase = new GetStationDetailUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        assertThatThrownBy(() -> useCase.execute(stationId))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND);
    }

    @Test
    void getStationDetail_shouldThrowInvalidRequest_whenStationIdIsNull() {
        GetStationDetailUseCaseImpl useCase = new GetStationDetailUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);
        verifyNoInteractions(stationDetailPort);
    }

    @Test
    void getStationAvailability_shouldDelegateWithClockInstant_whenStationExists() {
        UUID stationId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        StationAvailability expected = new StationAvailability(
                stationId,
                StationStatus.ACTIVE,
                AvailabilityState.UNKNOWN,
                List.of(),
                FIXED_NOW
        );
        when(stationDetailPort.findStationAvailabilityById(stationId, FIXED_NOW)).thenReturn(Optional.of(expected));
        GetStationAvailabilityUseCaseImpl useCase = new GetStationAvailabilityUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        StationAvailability actual = useCase.execute(stationId);

        assertThat(actual).isSameAs(expected);
        verify(stationDetailPort).findStationAvailabilityById(stationId, FIXED_NOW);
    }

    @Test
    void getStationAvailability_shouldThrowStationNotFound_whenPortReturnsEmpty() {
        UUID stationId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        when(stationDetailPort.findStationAvailabilityById(stationId, FIXED_NOW)).thenReturn(Optional.empty());
        GetStationAvailabilityUseCaseImpl useCase = new GetStationAvailabilityUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        assertThatThrownBy(() -> useCase.execute(stationId))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND);
    }

    @Test
    void getStationAvailability_shouldThrowInvalidRequest_whenStationIdIsNull() {
        GetStationAvailabilityUseCaseImpl useCase = new GetStationAvailabilityUseCaseImpl(stationDetailPort, FIXED_CLOCK);

        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);
        verifyNoInteractions(stationDetailPort);
    }

    private static StationDetail sampleStationDetail(UUID stationId) {
        StationSummary summary = new StationSummary(
                stationId,
                "VinFast AEON Mall Long Biên",
                "27 Cổ Linh, Long Biên, Hà Nội",
                new GeoPoint(21.0268, 105.8992),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(),
                List.of(),
                new BigDecimal("120.00"),
                OpeningStatus.OPEN,
                List.of(),
                "1900232389",
                null,
                FIXED_NOW,
                FIXED_NOW
        );

        return new StationDetail(summary, false, List.of(), List.of(), FIXED_NOW);
    }
}

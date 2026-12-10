package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationWritePort;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationAdminUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final UUID STATION_ID = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");
    private static final UUID OPERATOR_ID = UUID.fromString("ec6a61f3-4924-4a3d-9230-e4ea6415d979");

    @Mock
    private StationWritePort stationWritePort;

    @Mock
    private StationDetailPort stationDetailPort;

    private CreateStationUseCaseImpl createStationUseCase;
    private UpdateStationUseCaseImpl updateStationUseCase;
    private DeactivateStationUseCaseImpl deactivateStationUseCase;

    @BeforeEach
    void setUp() {
        createStationUseCase = new CreateStationUseCaseImpl(stationWritePort, stationDetailPort, FIXED_CLOCK);
        updateStationUseCase = new UpdateStationUseCaseImpl(stationWritePort, stationDetailPort, FIXED_CLOCK);
        deactivateStationUseCase = new DeactivateStationUseCaseImpl(stationWritePort, FIXED_CLOCK);
    }

    @Test
    void createStation_shouldPersistAndReturnStationDetail() {
        StationWriteSpec spec = sampleWriteSpec();
        StationDetail expected = sampleDetail(STATION_ID);
        when(stationWritePort.createStation(spec, NOW)).thenReturn(STATION_ID);
        when(stationDetailPort.findStationDetailById(STATION_ID, NOW)).thenReturn(Optional.of(expected));

        StationDetail result = createStationUseCase.execute(new CreateStationCommand(spec));

        assertThat(result).isEqualTo(expected);
        verify(stationWritePort).createStation(spec, NOW);
        verify(stationDetailPort).findStationDetailById(STATION_ID, NOW);
    }

    @Test
    void updateStation_shouldReturnUpdatedDetailWhenStationExists() {
        StationWriteSpec spec = sampleWriteSpec();
        StationDetail expected = sampleDetail(STATION_ID);
        when(stationWritePort.updateStation(STATION_ID, spec, NOW)).thenReturn(true);
        when(stationDetailPort.findStationDetailById(STATION_ID, NOW)).thenReturn(Optional.of(expected));

        StationDetail result = updateStationUseCase.execute(new UpdateStationCommand(STATION_ID, spec));

        assertThat(result).isEqualTo(expected);
        verify(stationWritePort).updateStation(STATION_ID, spec, NOW);
    }

    @Test
    void updateStation_shouldThrowNotFoundWhenStationDoesNotExist() {
        StationWriteSpec spec = sampleWriteSpec();
        when(stationWritePort.updateStation(STATION_ID, spec, NOW)).thenReturn(false);

        assertThatThrownBy(() -> updateStationUseCase.execute(new UpdateStationCommand(STATION_ID, spec)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));
    }

    @Test
    void deactivateStation_shouldSucceedWhenStationExists() {
        when(stationWritePort.deactivateStation(STATION_ID, NOW)).thenReturn(true);

        deactivateStationUseCase.execute(STATION_ID);

        verify(stationWritePort).deactivateStation(STATION_ID, NOW);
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

    private static StationDetail sampleDetail(UUID stationId) {
        StationSummary summary = new StationSummary(
                stationId,
                "Trạm sạc nhanh Mỹ Đình",
                "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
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
}

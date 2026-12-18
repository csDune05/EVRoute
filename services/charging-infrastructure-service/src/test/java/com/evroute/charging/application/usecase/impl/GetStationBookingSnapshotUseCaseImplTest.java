package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.BookableCapabilitySnapshot;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.OperatorSummary;
import com.evroute.charging.domain.model.projection.StationBookingSnapshot;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.service.EffectivePriceResolver;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetStationBookingSnapshotUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-17T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private StationDetailPort stationDetailPort;

    private GetStationBookingSnapshotUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetStationBookingSnapshotUseCaseImpl(
                stationDetailPort,
                new EffectivePriceResolver(),
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldFlattenCapabilitiesAndResolveEffectivePrice() {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID serviceId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID operatorId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        UUID capabilityId = UUID.fromString("44444444-4444-4444-4444-444444444444");

        StationSummary summary = new StationSummary(
                stationId,
                "Trạm sạc EVsafe Cầu Giấy",
                "Số 10 Xuân Thủy, Cầu Giấy, Hà Nội",
                new GeoPoint(21.0368, 105.7824),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.MOTORBIKE_CHARGING),
                List.of(new OperatorSummary(operatorId, "EVsafe")),
                List.of(new ConnectorTypeSummary("AC_SOCKET", "Ổ cắm AC")),
                new BigDecimal("2.20"),
                OpeningStatus.OPEN,
                List.of(),
                null,
                null,
                NOW,
                NOW
        );

        StationService service = new StationService(
                serviceId,
                new OperatorSummary(operatorId, "EVsafe"),
                StationServiceType.MOTORBIKE_CHARGING,
                StationServiceStatus.OPERATIONAL,
                NOW,
                List.of(new ChargingCapability(
                        capabilityId,
                        new ConnectorTypeSummary("AC_SOCKET", "Ổ cắm AC"),
                        ChargingCurrentType.AC,
                        new BigDecimal("2.20"),
                        1, 1, 6, 6, 4,
                        AvailabilityState.AVAILABLE,
                        AvailabilityFreshness.FRESH,
                        NOW,
                        NOW,
                        NOW
                )),
                List.of(),
                List.of(new ServicePrice(
                        UUID.randomUUID(),
                        ServicePriceType.PER_KWH,
                        new Money(new BigDecimal("5000.00"), "VND"),
                        null,
                        null,
                        "Giá chuẩn",
                        NOW
                )),
                NOW,
                NOW
        );

        StationDetail detail = new StationDetail(summary, false, List.of(), List.of(service), NOW);
        when(stationDetailPort.findStationDetailById(stationId, NOW)).thenReturn(Optional.of(detail));

        StationBookingSnapshot snapshot = useCase.execute(stationId);

        assertThat(snapshot.stationId()).isEqualTo(stationId);
        assertThat(snapshot.bookable()).isTrue();
        assertThat(snapshot.status()).isEqualTo(StationStatus.ACTIVE);
        assertThat(snapshot.capabilities()).hasSize(1);

        BookableCapabilitySnapshot cap = snapshot.capabilities().getFirst();
        assertThat(cap.capabilityId()).isEqualTo(capabilityId);
        assertThat(cap.serviceType()).isEqualTo(StationServiceType.MOTORBIKE_CHARGING);
        assertThat(cap.connectorTypeCode()).isEqualTo("AC_SOCKET");
        assertThat(cap.totalCount()).isEqualTo(6);
        assertThat(cap.availableCount()).isEqualTo(4);
        assertThat(cap.referencePriceType()).isEqualTo(ServicePriceType.PER_KWH);
        assertThat(cap.referencePriceAmount()).isEqualByComparingTo("5000.00");
        assertThat(cap.referencePriceCurrency()).isEqualTo("VND");
    }

    @Test
    void execute_shouldThrowNotFoundWhenMissingAndInvalidRequestWhenNull() {
        UUID missingId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(stationDetailPort.findStationDetailById(missingId, NOW)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(missingId))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));

        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    @Test
    void execute_shouldNotInvokePortWhenStationIdIsNull() {
        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(DomainException.class);
        verifyNoInteractions(stationDetailPort);
    }
}

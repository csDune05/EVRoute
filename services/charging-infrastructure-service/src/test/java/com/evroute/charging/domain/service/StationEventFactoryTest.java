package com.evroute.charging.domain.service;

import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.OperatorSummary;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.BatterySwapAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;
import com.evroute.charging.domain.model.valueobject.ChargingAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StationEventFactoryTest {

    private static final Instant NOW = Instant.parse("2026-12-11T08:00:00Z");
    private static final UUID STATION_ID = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");
    private static final UUID OPERATOR_ID = UUID.fromString("ec6a61f3-4924-4a3d-9230-e4ea6415d979");
    private static final UUID SERVICE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID CAP_ID_1 = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID CAP_ID_2 = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private final StationEventFactory factory = new StationEventFactory();

    @Test
    void buildProfileChangedEvent_shouldFlattenScheduleServicesAndLowConfidenceFlag() {
        StationSummary summary = new StationSummary(
                STATION_ID,
                "Vincom Mỹ Đình",
                "Số 1 Lê Đức Thọ, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(new OperatorSummary(OPERATOR_ID, "VinFast")),
                List.of(new ConnectorTypeSummary("CCS2", "CCS Combo 2")),
                new BigDecimal("60"),
                OpeningStatus.OPEN,
                List.of(),
                "1900232389",
                null,
                null,
                NOW
        );

        ChargingCapability capability = new ChargingCapability(
                CAP_ID_1,
                new ConnectorTypeSummary("CCS2", "CCS Combo 2"),
                ChargingCurrentType.DC,
                new BigDecimal("60"),
                2, 2, 4, 4, 3,
                AvailabilityState.AVAILABLE,
                AvailabilityFreshness.FRESH,
                NOW,
                NOW,
                NOW
        );

        ServicePrice price = new ServicePrice(
                UUID.randomUUID(),
                ServicePriceType.PER_KWH,
                new Money(new BigDecimal("3858"), "VND"),
                LocalTime.of(6, 0),
                LocalTime.of(22, 0),
                "Giờ tiêu chuẩn",
                NOW
        );

        StationService service = new StationService(
                SERVICE_ID,
                new OperatorSummary(OPERATOR_ID, "VinFast"),
                StationServiceType.CAR_CHARGING,
                StationServiceStatus.OPERATIONAL,
                NOW,
                List.of(capability),
                List.of(),
                List.of(price),
                NOW,
                NOW
        );

        StationDetail detail = new StationDetail(
                summary,
                true,
                List.of(new DailyOpeningHours(
                        DayOfWeekCode.MONDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.OPEN_24_HOURS, null, null))
                )),
                List.of(service),
                NOW
        );

        StationProfileChangedEvent event = factory.buildProfileChangedEvent(
                detail,
                factory.hasLowCoordinateConfidence("note with coordinate_confidence=LOW"),
                StationProfileEventSourceAction.CREATED,
                NOW
        );

        assertThat(event.eventType()).isEqualTo("STATION_PROFILE_CHANGED");
        assertThat(event.schemaVersion()).isEqualTo(1);
        assertThat(event.stationId()).isEqualTo(STATION_ID);
        assertThat(event.bookable()).isTrue();
        assertThat(event.coordinateConfidenceLow()).isTrue();
        assertThat(event.connectorTypeCodes()).containsExactly("CCS2");
        assertThat(event.currentTypes()).containsExactly(ChargingCurrentType.DC);
        assertThat(event.openingPeriods()).hasSize(1);
        assertThat(event.services()).hasSize(1);
        assertThat(event.services().getFirst().priceRules()).hasSize(1);
        assertThat(event.services().getFirst().priceRules().getFirst().amount()).isEqualByComparingTo("3858");
    }

    @Test
    void buildAvailabilityChangedEvent_shouldAggregateKnownCountsAndPreserveNullWhenUnknown() {
        Instant older = Instant.parse("2026-12-11T07:50:00Z");
        Instant newer = Instant.parse("2026-12-11T07:58:00Z");

        StationAvailability availability = new StationAvailability(
                STATION_ID,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                List.of(new StationServiceAvailability(
                        SERVICE_ID,
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        AvailabilityState.AVAILABLE,
                        List.of(
                                new ChargingAvailabilityItem(
                                        CAP_ID_1, "CCS2", new BigDecimal("60"), 4, 2,
                                        AvailabilityState.AVAILABLE, AvailabilityFreshness.FRESH, older
                                ),
                                new ChargingAvailabilityItem(
                                        CAP_ID_2, "TYPE_2", new BigDecimal("11"), 2, 1,
                                        AvailabilityState.AVAILABLE, AvailabilityFreshness.FRESH, newer
                                )
                        ),
                        List.of(new BatterySwapAvailabilityItem(
                                UUID.randomUUID(), "Selex", null, null,
                                AvailabilityState.UNKNOWN, AvailabilityFreshness.UNKNOWN, null
                        ))
                )),
                NOW
        );

        StationAvailabilityChangedEvent event = factory.buildAvailabilityChangedEvent(
                availability,
                StationAvailabilityEventSourceAction.AVAILABILITY_UPDATED,
                NOW
        );

        assertThat(event.eventType()).isEqualTo("STATION_AVAILABILITY_CHANGED");
        assertThat(event.totalOperationalPorts()).isEqualTo(6);
        assertThat(event.totalAvailablePorts()).isEqualTo(3);
        assertThat(event.totalOperationalSwapSlots()).isNull();
        assertThat(event.totalReadyBatteries()).isNull();
        assertThat(event.latestObservedAt()).isEqualTo(newer);
    }

    @Test
    void availabilityPatchSpec_shouldRejectEmptyDuplicateAndInvalidHierarchy() {
        assertThatThrownBy(() -> new StationAvailabilityPatchSpec(NOW, List.of(), List.of()))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));

        ChargingAvailabilityPatch item = new ChargingAvailabilityPatch(CAP_ID_1, 4, 2);

        assertThatThrownBy(() -> new StationAvailabilityPatchSpec(NOW, List.of(item, item), List.of()))
                .isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new ChargingAvailabilityPatch(CAP_ID_1, 2, 3))
                .isInstanceOf(DomainException.class);
    }
}

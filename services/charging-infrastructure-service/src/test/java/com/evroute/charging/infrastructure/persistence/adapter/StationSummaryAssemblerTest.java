package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.service.AvailabilityEvaluator;
import com.evroute.charging.domain.service.EffectivePriceResolver;
import com.evroute.charging.domain.service.OpeningHoursEvaluator;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.SwapCapabilityRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StationSummaryAssemblerTest {

    // Tuesday 2026-12-08 10:00:00+07:00 = 2026-12-08T03:00:00Z
    private static final Instant EVAL_TIME = Instant.parse("2026-12-08T03:00:00Z");

    private StationSummaryAssembler assembler;

    @BeforeEach
    void setUp() {
        assembler = new StationSummaryAssembler(
                new OpeningHoursEvaluator(),
                new EffectivePriceResolver(),
                new AvailabilityEvaluator(Duration.ofMinutes(15))
        );
    }

    @Test
    void toStationDetail_shouldAssembleSummaryOpeningHoursPricesAndCapabilities() {
        UUID stationId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID chargingServiceId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        UUID swapServiceId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
        UUID operatorId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

        StationCoreRow core = sampleCoreRow(stationId, StationStatus.ACTIVE);

        List<StationServiceRow> services = List.of(
                new StationServiceRow(
                        chargingServiceId, stationId, operatorId, "VinFast",
                        StationServiceType.CAR_CHARGING, StationServiceStatus.OPERATIONAL,
                        EVAL_TIME, EVAL_TIME, EVAL_TIME
                ),
                new StationServiceRow(
                        swapServiceId, stationId, operatorId, "VinFast",
                        StationServiceType.BATTERY_SWAP, StationServiceStatus.OPERATIONAL,
                        EVAL_TIME, EVAL_TIME, EVAL_TIME
                )
        );

        List<ChargingCapabilityRow> chargingRows = List.of(
                new ChargingCapabilityRow(
                        UUID.randomUUID(), chargingServiceId, stationId,
                        "CCS2", "CCS Combo 2", ChargingCurrentType.DC, new BigDecimal("120.00"),
                        2, 2, 4, 4, 2, EVAL_TIME.minusSeconds(120), EVAL_TIME, EVAL_TIME
                ),
                new ChargingCapabilityRow(
                        UUID.randomUUID(), chargingServiceId, stationId,
                        "TYPE2", "Type 2", ChargingCurrentType.AC, new BigDecimal("11.00"),
                        2, 2, 2, 2, null, null, EVAL_TIME, EVAL_TIME
                )
        );

        List<SwapCapabilityRow> swapRows = List.of(
                new SwapCapabilityRow(
                        UUID.randomUUID(), swapServiceId, stationId,
                        "SELEX_BP", new BigDecimal("1.50"),
                        1, 1, 12, 12, 5, EVAL_TIME.minus(Duration.ofMinutes(30)), EVAL_TIME, EVAL_TIME
                )
        );

        List<ServicePriceRow> priceRows = List.of(
                new ServicePriceRow(
                        UUID.randomUUID(), chargingServiceId, stationId,
                        ServicePriceType.PER_KWH, new BigDecimal("3858.00"), "VND",
                        LocalTime.of(8, 0), LocalTime.of(17, 0), "Giờ bình thường", EVAL_TIME
                ),
                new ServicePriceRow(
                        UUID.randomUUID(), chargingServiceId, stationId,
                        ServicePriceType.PER_KWH, new BigDecimal("4500.00"), "VND",
                        LocalTime.of(17, 0), LocalTime.of(22, 0), "Giờ cao điểm", EVAL_TIME
                ),
                new ServicePriceRow(
                        UUID.randomUUID(), swapServiceId, stationId,
                        ServicePriceType.PER_SWAP, new BigDecimal("14000.00"), "VND",
                        null, null, "Đổi 1 pin", EVAL_TIME
                )
        );

        List<OpeningPeriodRow> openingRows = List.of(
                new OpeningPeriodRow(
                        stationId, DayOfWeekCode.TUESDAY, 1, OpeningPeriodType.TIME_RANGE,
                        LocalTime.of(7, 0), LocalTime.of(22, 0)
                )
        );

        StationDetail detail = assembler.toStationDetail(
                core, services, chargingRows, swapRows, priceRows, openingRows, EVAL_TIME
        );

        assertThat(detail.openingHoursKnown()).isTrue();
        assertThat(detail.summary().openingStatus()).isEqualTo(OpeningStatus.OPEN);
        assertThat(detail.summary().maximumPowerKw()).isEqualByComparingTo("120.00");
        assertThat(detail.summary().operators()).hasSize(1);
        assertThat(detail.summary().serviceTypes())
                .containsExactlyInAnyOrder(StationServiceType.CAR_CHARGING, StationServiceType.BATTERY_SWAP);
        assertThat(detail.summary().referencePrices()).hasSize(2);
        assertThat(detail.summary().referencePrices())
                .anySatisfy(p -> {
                    assertThat(p.priceType()).isEqualTo(ServicePriceType.PER_KWH);
                    assertThat(p.money().amount()).isEqualByComparingTo("3858.00");
                })
                .anySatisfy(p -> {
                    assertThat(p.priceType()).isEqualTo(ServicePriceType.PER_SWAP);
                    assertThat(p.money().amount()).isEqualByComparingTo("14000.00");
                });

        assertThat(detail.services()).hasSize(2);
        assertThat(detail.services().getFirst().chargingCapabilities().get(0).availabilityState())
                .isEqualTo(AvailabilityState.AVAILABLE);
        assertThat(detail.services().getFirst().chargingCapabilities().get(0).availabilityFreshness())
                .isEqualTo(AvailabilityFreshness.FRESH);

        // Null availablePortCount stays null and maps to UNKNOWN, never fabricated as 0
        assertThat(detail.services().getFirst().chargingCapabilities().get(1).availablePortCount()).isNull();
        assertThat(detail.services().getFirst().chargingCapabilities().get(1).availabilityState())
                .isEqualTo(AvailabilityState.UNKNOWN);
        assertThat(detail.services().getFirst().chargingCapabilities().get(1).availabilityFreshness())
                .isEqualTo(AvailabilityFreshness.UNKNOWN);

        // Observed 30 min ago with 15-min TTL -> STALE -> state UNKNOWN
        assertThat(detail.services().get(1).batterySwapCapabilities().getFirst().availabilityFreshness())
                .isEqualTo(AvailabilityFreshness.STALE);
        assertThat(detail.services().get(1).batterySwapCapabilities().getFirst().availabilityState())
                .isEqualTo(AvailabilityState.UNKNOWN);
    }

    @Test
    void toStationDetail_shouldSetOpeningHoursKnownFalseAndStatusUnknown_whenNoOpeningRows() {
        UUID stationId = UUID.randomUUID();
        StationCoreRow core = sampleCoreRow(stationId, StationStatus.ACTIVE);

        StationDetail detail = assembler.toStationDetail(
                core, List.of(), List.of(), List.of(), List.of(), List.of(), EVAL_TIME
        );

        assertThat(detail.openingHoursKnown()).isFalse();
        assertThat(detail.openingHours()).isEmpty();
        assertThat(detail.summary().openingStatus()).isEqualTo(OpeningStatus.UNKNOWN);
        assertThat(detail.summary().maximumPowerKw()).isNull();
    }

    @Test
    void toStationAvailability_shouldRollupFreshAvailableAndPreserveNullUnknownCounts() {
        UUID stationId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID operatorId = UUID.randomUUID();
        StationCoreRow core = sampleCoreRow(stationId, StationStatus.ACTIVE);

        List<StationServiceRow> services = List.of(
                new StationServiceRow(
                        serviceId, stationId, operatorId, "VinFast",
                        StationServiceType.CAR_CHARGING, StationServiceStatus.OPERATIONAL,
                        EVAL_TIME, EVAL_TIME, EVAL_TIME
                )
        );
        List<ChargingCapabilityRow> chargingRows = List.of(
                new ChargingCapabilityRow(
                        UUID.randomUUID(), serviceId, stationId,
                        "CCS2", "CCS Combo 2", ChargingCurrentType.DC, new BigDecimal("60.00"),
                        1, 1, 2, 2, 0, EVAL_TIME.minusSeconds(60), EVAL_TIME, EVAL_TIME
                ),
                new ChargingCapabilityRow(
                        UUID.randomUUID(), serviceId, stationId,
                        "CCS2", "CCS Combo 2", ChargingCurrentType.DC, new BigDecimal("120.00"),
                        1, 1, 2, 2, null, null, EVAL_TIME, EVAL_TIME
                )
        );

        StationAvailability availability = assembler.toStationAvailability(
                core, services, chargingRows, List.of(), EVAL_TIME
        );

        assertThat(availability.stationId()).isEqualTo(stationId);
        assertThat(availability.stationStatus()).isEqualTo(StationStatus.ACTIVE);
        assertThat(availability.generatedAt()).isEqualTo(EVAL_TIME);

        // One FULL + one UNKNOWN -> service & station rollup to UNKNOWN (cannot assume all full)
        assertThat(availability.state()).isEqualTo(AvailabilityState.UNKNOWN);
        assertThat(availability.services()).hasSize(1);

        List<ChargingAvailabilityItem> items = availability.services().getFirst().charging();
        assertThat(items.get(0).state()).isEqualTo(AvailabilityState.FULL);
        assertThat(items.get(0).freshness()).isEqualTo(AvailabilityFreshness.FRESH);
        assertThat(items.get(1).availablePortCount()).isNull();
        assertThat(items.get(1).state()).isEqualTo(AvailabilityState.UNKNOWN);
    }

    private static StationCoreRow sampleCoreRow(UUID stationId, StationStatus status) {
        return new StationCoreRow(
                stationId,
                "VinFast AEON Mall Long Biên",
                "27 Cổ Linh, Long Biên, Hà Nội",
                new BigDecimal("21.02680000"),
                new BigDecimal("105.89920000"),
                12,
                "LONG_BIEN",
                "Long Biên",
                "Hà Nội",
                "DISTRICT",
                "Asia/Ho_Chi_Minh",
                status,
                true,
                "1900232389",
                "https://cdn.evroute.vn/station.jpg",
                EVAL_TIME,
                EVAL_TIME.minusSeconds(3600),
                EVAL_TIME,
                null
        );
    }
}

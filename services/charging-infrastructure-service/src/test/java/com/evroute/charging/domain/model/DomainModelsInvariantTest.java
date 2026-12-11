package com.evroute.charging.domain.model;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.SortDirection;
import com.evroute.charging.domain.enums.StationSortField;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.Station;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelsInvariantTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-01T03:00:00Z");

    @Test
    void station_shouldRequireLocationWhenActiveAndAllowNullLocationWhenInactive() {
        Station inactiveWithoutLocation = new Station(
                UUID.randomUUID(),
                UUID.randomUUID(),
                12,
                "Trạm đang khảo sát",
                "Long Biên, Hà Nội",
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.INACTIVE,
                List.of(),
                null,
                FIXED_INSTANT,
                FIXED_INSTANT
        );

        assertThat(inactiveWithoutLocation.location()).isNull();
        assertThat(inactiveWithoutLocation.hasKnownOpeningHours()).isFalse();

        assertThatThrownBy(() -> new Station(
                UUID.randomUUID(),
                UUID.randomUUID(),
                12,
                "Trạm active thiếu tọa độ",
                "Long Biên, Hà Nội",
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                List.of(),
                null,
                FIXED_INSTANT,
                FIXED_INSTANT
        )).isInstanceOf(DomainException.class);

        Station validActive = new Station(
                UUID.randomUUID(),
                UUID.randomUUID(),
                12,
                "Vincom Plaza Long Biên",
                "7-9 Nguyễn Văn Linh, Long Biên, Hà Nội",
                new GeoPoint(21.050246, 105.893321),
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                List.of(),
                null,
                FIXED_INSTANT,
                FIXED_INSTANT
        );

        assertThat(validActive.location()).isNotNull();
    }

    @Test
    void filterCriteria_shouldDefaultStatusToActiveAndValidateCrossFieldRules() {
        StationFilterCriteria criteria = StationFilterCriteria.builder()
                .searchQuery("  Vincom Long Biên  ")
                .build();

        assertThat(criteria.statuses()).containsExactly(StationStatus.ACTIVE);
        assertThat(criteria.normalizedSearchQuery()).isEqualTo("vincom long bien");

        assertThatThrownBy(() -> StationFilterCriteria.builder()
                .maxPriceAmount(new BigDecimal("5000"))
                .build())
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).violations())
                        .extracting(v -> v.field()).containsExactly("priceType"));

        assertThatThrownBy(() -> StationFilterCriteria.builder()
                .minPowerKw(new BigDecimal("120"))
                .maxPowerKw(new BigDecimal("60"))
                .build())
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).violations())
                        .extracting(v -> v.field()).containsExactly("minPowerKw"));
    }

    @Test
    void stationSort_parse_shouldSupportMaxPowerAndRejectUnknownExpression() {
        StationSort sort = StationSort.parse("maxPowerKw,desc");

        assertThat(sort.field()).isEqualTo(StationSortField.MAX_POWER_KW);
        assertThat(sort.direction()).isEqualTo(SortDirection.DESC);

        assertThatThrownBy(() -> StationSort.parse("DROP TABLE stations"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void chargingAndSwapCapabilities_shouldEnforceCountHierarchyAndAllowNulls() {
        ChargingCapability validUnknown = new ChargingCapability(
                UUID.randomUUID(),
                new ConnectorTypeSummary("CCS2", "CCS Combo 2"),
                ChargingCurrentType.DC,
                new BigDecimal("60.00"),
                2,
                null,
                4,
                null,
                null,
                AvailabilityState.UNKNOWN,
                AvailabilityFreshness.UNKNOWN,
                null,
                FIXED_INSTANT,
                FIXED_INSTANT
        );

        assertThat(validUnknown.availablePortCount()).isNull();

        assertThatThrownBy(() -> new ChargingCapability(
                UUID.randomUUID(),
                null,
                ChargingCurrentType.DC,
                new BigDecimal("60.00"),
                2,
                2,
                4,
                2,
                3,
                AvailabilityState.AVAILABLE,
                AvailabilityFreshness.FRESH,
                FIXED_INSTANT,
                FIXED_INSTANT,
                FIXED_INSTANT
        )).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new BatterySwapCapability(
                UUID.randomUUID(),
                "VinFast LFP",
                new BigDecimal("1.50"),
                2,
                2,
                12,
                10,
                11,
                AvailabilityState.AVAILABLE,
                AvailabilityFreshness.FRESH,
                FIXED_INSTANT,
                FIXED_INSTANT,
                FIXED_INSTANT
        )).isInstanceOf(DomainException.class);
    }

    @Test
    void moneyOpeningPeriodAndServicePrice_shouldEnforceDomainInvariants() {
        Money vnd = new Money(new BigDecimal("3858.00"), "vnd");

        assertThat(vnd.currency()).isEqualTo("VND");

        assertThatThrownBy(() -> new Money(new BigDecimal("-1"), "VND"))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new OpeningPeriod(1, OpeningPeriodType.TIME_RANGE, LocalTime.of(8, 0), null))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new OpeningPeriod(1, OpeningPeriodType.OPEN_24_HOURS, LocalTime.of(0, 0), null))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new ServicePrice(
                UUID.randomUUID(),
                ServicePriceType.PER_KWH,
                vnd,
                LocalTime.of(22, 0),
                null,
                null,
                FIXED_INSTANT
        )).isInstanceOf(DomainException.class);
    }
}

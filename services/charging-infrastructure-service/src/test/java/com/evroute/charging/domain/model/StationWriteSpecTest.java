package com.evroute.charging.domain.model;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.ServicePriceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.model.valueobject.SwapCapabilityWriteSpec;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StationWriteSpecTest {

    private static final UUID OPERATOR_ID = UUID.fromString("ec6a61f3-4924-4a3d-9230-e4ea6415d979");
    private static final GeoPoint HANOI_POINT = new GeoPoint(21.028915, 105.768112);

    @Test
    void stationWriteSpec_shouldApplyDefaultsWhenOptionalFieldsOmitted() {
        ChargingCapabilityWriteSpec cap = new ChargingCapabilityWriteSpec(
                "CCS2", null, new BigDecimal("60"), 2, 2, 4, 4, 3, null, null
        );
        StationServiceWriteSpec service = new StationServiceWriteSpec(
                OPERATOR_ID, StationServiceType.CAR_CHARGING, null, List.of(cap), List.of(), List.of()
        );

        StationWriteSpec spec = new StationWriteSpec(
                "  Trạm sạc Mỹ Đình  ",
                "  Số 1 Lê Đức Thọ, Hà Nội  ",
                HANOI_POINT,
                9,
                null,
                null,
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(service)
        );

        assertThat(spec.name()).isEqualTo("Trạm sạc Mỹ Đình");
        assertThat(spec.address()).isEqualTo("Số 1 Lê Đức Thọ, Hà Nội");
        assertThat(spec.timezone()).isEqualTo(GeoConstants.DEFAULT_TIMEZONE);
        assertThat(spec.services().getFirst().status()).isEqualTo(StationServiceStatus.OPERATIONAL);
        assertThat(spec.services().getFirst().chargingCapabilities().getFirst().currentType())
                .isEqualTo(ChargingCurrentType.UNKNOWN);
    }

    @Test
    void stationWriteSpec_shouldRejectActiveStationWithoutLocation() {
        StationServiceWriteSpec service = validCarService();

        assertThatThrownBy(() -> new StationWriteSpec(
                "Trạm không tọa độ",
                "Số 1 Lê Đức Thọ, Hà Nội",
                null,
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(service)
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST);
                    assertThat(domainEx.violations()).anyMatch(v -> v.field().equals("location"));
                });
    }

    @Test
    void stationWriteSpec_shouldRejectDuplicateOperatorAndServiceTypeWithConflict() {
        StationServiceWriteSpec first = validCarService();
        StationServiceWriteSpec duplicate = validCarService();

        assertThatThrownBy(() -> new StationWriteSpec(
                "Trạm trùng dịch vụ",
                "Số 1 Lê Đức Thọ, Hà Nội",
                HANOI_POINT,
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(first, duplicate)
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.RESOURCE_CONFLICT));
    }

    @Test
    void stationWriteSpec_shouldRejectDuplicateOpeningHoursDay() {
        DailyOpeningHours monday = new DailyOpeningHours(
                DayOfWeekCode.MONDAY,
                List.of(new OpeningPeriod(1, OpeningPeriodType.OPEN_24_HOURS, null, null))
        );

        assertThatThrownBy(() -> new StationWriteSpec(
                "Trạm trùng lịch",
                "Số 1 Lê Đức Thọ, Hà Nội",
                HANOI_POINT,
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(monday, monday),
                List.of(validCarService())
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));
    }

    @Test
    void stationServiceWriteSpec_shouldRejectMismatchedCapabilityType() {
        ChargingCapabilityWriteSpec chargingCap = new ChargingCapabilityWriteSpec(
                "CCS2", ChargingCurrentType.DC, new BigDecimal("60"), 1, 1, 2, 2, 1, null, null
        );
        SwapCapabilityWriteSpec swapCap = new SwapCapabilityWriteSpec(
                "Selex BP-48V", new BigDecimal("1.5"), 1, 1, 10, 10, 8, null, null
        );

        assertThatThrownBy(() -> new StationServiceWriteSpec(
                OPERATOR_ID, StationServiceType.BATTERY_SWAP, StationServiceStatus.OPERATIONAL,
                List.of(chargingCap), List.of(), List.of()
        )).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new StationServiceWriteSpec(
                OPERATOR_ID, StationServiceType.CAR_CHARGING, StationServiceStatus.OPERATIONAL,
                List.of(), List.of(swapCap), List.of()
        )).isInstanceOf(DomainException.class);
    }

    @Test
    void capabilityAndPriceSpecs_shouldRejectInvalidCountsAndPartialTimeWindow() {
        assertThatThrownBy(() -> new ChargingCapabilityWriteSpec(
                "CCS2", ChargingCurrentType.DC, new BigDecimal("60"), 2, 2, 4, 3, 4, null, null
        )).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new SwapCapabilityWriteSpec(
                "Selex", new BigDecimal("1.5"), 1, 2, 10, 10, 5, null, null
        )).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new ServicePriceWriteSpec(
                ServicePriceType.PER_KWH,
                new Money(new BigDecimal("3858"), "VND"),
                LocalTime.of(8, 0),
                null,
                "Thiếu endTime"
        )).isInstanceOf(DomainException.class);
    }

    private static StationServiceWriteSpec validCarService() {
        return new StationServiceWriteSpec(
                OPERATOR_ID,
                StationServiceType.CAR_CHARGING,
                StationServiceStatus.OPERATIONAL,
                List.of(new ChargingCapabilityWriteSpec(
                        "CCS2", ChargingCurrentType.DC, new BigDecimal("60"), 2, 2, 4, 4, 3, null, null
                )),
                List.of(),
                List.of(new ServicePriceWriteSpec(
                        ServicePriceType.PER_KWH,
                        new Money(new BigDecimal("3858"), "VND"),
                        null,
                        null,
                        "Giá tiêu chuẩn"
                ))
        );
    }
}

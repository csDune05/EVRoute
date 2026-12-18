package com.evroute.charging.presentation.rest.mapper;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.model.valueobject.ChargingAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.ServicePriceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.model.valueobject.SwapAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.SwapCapabilityWriteSpec;
import com.evroute.charging.presentation.rest.dto.request.ChargingAvailabilityPatchRequest;
import com.evroute.charging.presentation.rest.dto.request.ChargingCapabilityWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.DailyOpeningHoursRequest;
import com.evroute.charging.presentation.rest.dto.request.GeoPointRequest;
import com.evroute.charging.presentation.rest.dto.request.OpeningPeriodRequest;
import com.evroute.charging.presentation.rest.dto.request.ServicePriceWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.StationServiceWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.StationWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.SwapAvailabilityPatchRequest;
import com.evroute.charging.presentation.rest.dto.request.SwapCapabilityWriteRequest;
import com.evroute.charging.presentation.rest.dto.request.UpdateStationAvailabilityRequest;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Component
public class StationAdminRestMapper {

    private static final String DEFAULT_CURRENCY = "VND";

    public StationWriteSpec toWriteSpec(StationWriteRequest request) {
        if (request == null) {
            throw DomainException.invalidField("station", "nội dung request không được để trống");
        }

        return new StationWriteSpec(
                request.name(),
                request.address(),
                toGeoPoint(request.location()),
                request.administrativeAreaId(),
                request.dataSourceId(),
                request.timezone(),
                request.phoneNumber(),
                request.imageUrl(),
                request.status(),
                request.bookable(),
                request.lastVerifiedAt(),
                request.note(),
                toDailyOpeningHours(request.openingHours()),
                toStationServices(request.services())
        );
    }

    public StationAvailabilityPatchSpec toAvailabilityPatchSpec(UpdateStationAvailabilityRequest request) {
        if (request == null) {
            throw DomainException.invalidField("availability", "nội dung request không được để trống");
        }

        List<ChargingAvailabilityPatch> charging = request.charging() == null
                ? List.of()
                : request.charging().stream()
                .map(StationAdminRestMapper::toChargingPatch)
                .toList();
        List<SwapAvailabilityPatch> swaps = request.batterySwap() == null
                ? List.of()
                : request.batterySwap().stream()
                .map(StationAdminRestMapper::toSwapPatch)
                .toList();

        return new StationAvailabilityPatchSpec(request.observedAt(), charging, swaps);
    }

    private static ChargingAvailabilityPatch toChargingPatch(ChargingAvailabilityPatchRequest req) {
        if (req == null) {
            throw DomainException.invalidField("charging", "phần tử cập nhật không được null");
        }

        return new ChargingAvailabilityPatch(
                req.capabilityId(),
                req.operationalPortCount(),
                req.availablePortCount()
        );
    }

    private static SwapAvailabilityPatch toSwapPatch(SwapAvailabilityPatchRequest req) {
        if (req == null) {
            throw DomainException.invalidField("batterySwap", "phần tử cập nhật không được null");
        }

        return new SwapAvailabilityPatch(
                req.capabilityId(),
                req.operationalSlotCount(),
                req.readyBatteryCount()
        );
    }

    private static GeoPoint toGeoPoint(GeoPointRequest location) {
        if (location == null) {
            return null;
        }
        if (location.latitude() == null || location.longitude() == null) {
            throw DomainException.invalidField("location", "latitude và longitude đều bắt buộc khi cung cấp tọa độ");
        }

        return new GeoPoint(location.latitude(), location.longitude());
    }

    private static List<DailyOpeningHours> toDailyOpeningHours(List<DailyOpeningHoursRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(daily -> new DailyOpeningHours(
                        daily.dayOfWeek(),
                        toOpeningPeriods(daily.periods())
                ))
                .toList();
    }

    private static List<OpeningPeriod> toOpeningPeriods(List<OpeningPeriodRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(period -> new OpeningPeriod(
                        period.periodNumber() == null ? 0 : period.periodNumber(),
                        period.type(),
                        parseLocalTime(period.opensAt(), "opensAt"),
                        parseLocalTime(period.closesAt(), "closesAt")
                ))
                .toList();
    }

    private static List<StationServiceWriteSpec> toStationServices(List<StationServiceWriteRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(service -> new StationServiceWriteSpec(
                        service.operatorId(),
                        service.serviceType(),
                        service.status(),
                        toChargingCapabilities(service.chargingCapabilities()),
                        toSwapCapabilities(service.swapCapabilities()),
                        toPrices(service.prices())
                ))
                .toList();
    }

    private static List<ChargingCapabilityWriteSpec> toChargingCapabilities(
            List<ChargingCapabilityWriteRequest> requests
    ) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(cap -> new ChargingCapabilityWriteSpec(
                        cap.connectorTypeCode(),
                        cap.currentType(),
                        cap.maxPowerKw(),
                        cap.totalChargerCount(),
                        cap.operationalChargerCount(),
                        cap.totalPortCount(),
                        cap.operationalPortCount(),
                        cap.availablePortCount(),
                        cap.availabilityObservedAt(),
                        cap.note()
                ))
                .toList();
    }

    private static List<SwapCapabilityWriteSpec> toSwapCapabilities(List<SwapCapabilityWriteRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(cap -> new SwapCapabilityWriteSpec(
                        cap.compatibleBatteryType(),
                        cap.batteryCapacityKwh(),
                        cap.totalCabinetCount(),
                        cap.operationalCabinetCount(),
                        cap.totalSlotCount(),
                        cap.operationalSlotCount(),
                        cap.readyBatteryCount(),
                        cap.availabilityObservedAt(),
                        cap.note()
                ))
                .toList();
    }

    private static List<ServicePriceWriteSpec> toPrices(List<ServicePriceWriteRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        return requests.stream()
                .map(price -> new ServicePriceWriteSpec(
                        price.priceType(),
                        new Money(
                                price.amount(),
                                price.currency() == null || price.currency().isBlank()
                                        ? DEFAULT_CURRENCY
                                        : price.currency()
                        ),
                        parseLocalTime(price.startTime(), "startTime"),
                        parseLocalTime(price.endTime(), "endTime"),
                        price.description()
                ))
                .toList();
    }

    private static LocalTime parseLocalTime(String raw, String field) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return LocalTime.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw DomainException.invalidField(field, "phải theo định dạng giờ hợp lệ HH:mm hoặc HH:mm:ss");
        }
    }
}

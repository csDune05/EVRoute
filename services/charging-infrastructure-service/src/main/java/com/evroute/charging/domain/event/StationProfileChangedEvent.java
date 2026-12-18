package com.evroute.charging.domain.event;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.AdministrativeAreaSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationProfileChangedEvent(
        UUID eventId,
        String eventType,
        int schemaVersion,
        Instant occurredAt,
        UUID stationId,
        StationProfileEventSourceAction sourceAction,
        String name,
        String address,
        StationStatus status,
        boolean bookable,
        String timezone,
        GeoPoint location,
        boolean coordinateConfidenceLow,
        AdministrativeAreaSummary administrativeArea,
        List<StationServiceType> serviceTypes,
        List<String> connectorTypeCodes,
        List<ChargingCurrentType> currentTypes,
        BigDecimal maximumPowerKw,
        boolean openingHoursKnown,
        List<OpeningPeriodSnapshot> openingPeriods,
        List<ServiceProfileSnapshot> services,
        Instant stationUpdatedAt
) {

    public static final String EVENT_TYPE = "STATION_PROFILE_CHANGED";
    public static final int SCHEMA_VERSION = 1;

    public StationProfileChangedEvent {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(eventType, "eventType must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(sourceAction, "sourceAction must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(address, "address must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(timezone, "timezone must not be null");
        Objects.requireNonNull(stationUpdatedAt, "stationUpdatedAt must not be null");
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
        connectorTypeCodes = connectorTypeCodes == null ? List.of() : List.copyOf(connectorTypeCodes);
        currentTypes = currentTypes == null ? List.of() : List.copyOf(currentTypes);
        openingPeriods = openingPeriods == null ? List.of() : List.copyOf(openingPeriods);
        services = services == null ? List.of() : List.copyOf(services);
    }

    public record OpeningPeriodSnapshot(
            DayOfWeekCode dayOfWeek,
            int periodNumber,
            OpeningPeriodType type,
            LocalTime opensAt,
            LocalTime closesAt
    ) {
        public OpeningPeriodSnapshot {
            Objects.requireNonNull(dayOfWeek, "dayOfWeek must not be null");
            Objects.requireNonNull(type, "type must not be null");
        }
    }

    public record PriceRuleSnapshot(
            ServicePriceType priceType,
            BigDecimal amount,
            String currency,
            LocalTime startTime,
            LocalTime endTime
    ) {
        public PriceRuleSnapshot {
            Objects.requireNonNull(priceType, "priceType must not be null");
            Objects.requireNonNull(amount, "amount must not be null");
            Objects.requireNonNull(currency, "currency must not be null");
        }
    }

    public record ChargingCapabilitySnapshot(
            UUID capabilityId,
            String connectorTypeCode,
            ChargingCurrentType currentType,
            BigDecimal maxPowerKw,
            Integer totalPortCount,
            Integer operationalPortCount
    ) {
        public ChargingCapabilitySnapshot {
            Objects.requireNonNull(capabilityId, "capabilityId must not be null");
            Objects.requireNonNull(currentType, "currentType must not be null");
        }
    }

    public record SwapCapabilitySnapshot(
            UUID capabilityId,
            String compatibleBatteryType,
            BigDecimal batteryCapacityKwh,
            Integer totalSlotCount,
            Integer operationalSlotCount
    ) {
        public SwapCapabilitySnapshot {
            Objects.requireNonNull(capabilityId, "capabilityId must not be null");
        }
    }

    public record ServiceProfileSnapshot(
            UUID serviceId,
            UUID operatorId,
            String operatorName,
            StationServiceType serviceType,
            StationServiceStatus serviceStatus,
            List<ChargingCapabilitySnapshot> chargingCapabilities,
            List<SwapCapabilitySnapshot> swapCapabilities,
            List<PriceRuleSnapshot> priceRules
    ) {
        public ServiceProfileSnapshot {
            Objects.requireNonNull(serviceId, "serviceId must not be null");
            Objects.requireNonNull(operatorId, "operatorId must not be null");
            Objects.requireNonNull(operatorName, "operatorName must not be null");
            Objects.requireNonNull(serviceType, "serviceType must not be null");
            Objects.requireNonNull(serviceStatus, "serviceStatus must not be null");
            chargingCapabilities = chargingCapabilities == null ? List.of() : List.copyOf(chargingCapabilities);
            swapCapabilities = swapCapabilities == null ? List.of() : List.copyOf(swapCapabilities);
            priceRules = priceRules == null ? List.of() : List.copyOf(priceRules);
        }
    }
}

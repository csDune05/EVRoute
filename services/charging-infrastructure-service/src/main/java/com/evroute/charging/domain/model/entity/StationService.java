package com.evroute.charging.domain.model.entity;

import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.model.projection.OperatorSummary;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationService(
        UUID id,
        OperatorSummary operator,
        StationServiceType serviceType,
        StationServiceStatus status,
        Instant statusUpdatedAt,
        List<ChargingCapability> chargingCapabilities,
        List<BatterySwapCapability> batterySwapCapabilities,
        List<ServicePrice> prices,
        Instant createdAt,
        Instant updatedAt
) {

    public StationService {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(operator, "operator must not be null");
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        chargingCapabilities = chargingCapabilities == null ? List.of() : List.copyOf(chargingCapabilities);
        batterySwapCapabilities = batterySwapCapabilities == null ? List.of() : List.copyOf(batterySwapCapabilities);
        prices = prices == null ? List.of() : List.copyOf(prices);
    }
}

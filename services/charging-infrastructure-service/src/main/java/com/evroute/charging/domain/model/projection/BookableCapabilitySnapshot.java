package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record BookableCapabilitySnapshot(
        UUID capabilityId,
        UUID serviceId,
        StationServiceType serviceType,
        StationServiceStatus serviceStatus,
        String connectorTypeCode,
        ChargingCurrentType currentType,
        BigDecimal maxPowerKw,
        String compatibleBatteryType,
        Integer totalCount,
        Integer operationalCount,
        Integer availableCount,
        ServicePriceType referencePriceType,
        BigDecimal referencePriceAmount,
        String referencePriceCurrency
) {

    public BookableCapabilitySnapshot {
        Objects.requireNonNull(capabilityId, "capabilityId must not be null");
        Objects.requireNonNull(serviceId, "serviceId must not be null");
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        Objects.requireNonNull(serviceStatus, "serviceStatus must not be null");
    }
}

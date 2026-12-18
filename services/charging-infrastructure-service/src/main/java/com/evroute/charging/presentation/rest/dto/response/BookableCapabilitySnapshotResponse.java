package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.math.BigDecimal;
import java.util.UUID;

public record BookableCapabilitySnapshotResponse(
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
}

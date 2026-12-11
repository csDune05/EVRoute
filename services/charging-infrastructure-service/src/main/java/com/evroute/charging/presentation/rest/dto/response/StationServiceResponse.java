package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StationServiceResponse(
        UUID id,
        OperatorSummaryResponse operator,
        StationServiceType serviceType,
        StationServiceStatus status,
        Instant statusUpdatedAt,
        List<ChargingCapabilityResponse> chargingCapabilities,
        List<SwapCapabilityResponse> swapCapabilities,
        List<ServicePriceResponse> prices,
        Instant createdAt,
        Instant updatedAt
) {
}

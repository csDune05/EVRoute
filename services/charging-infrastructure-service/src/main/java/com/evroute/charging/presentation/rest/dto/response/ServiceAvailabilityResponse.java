package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.util.List;
import java.util.UUID;

public record ServiceAvailabilityResponse(
        UUID serviceId,
        StationServiceType serviceType,
        StationServiceStatus serviceStatus,
        AvailabilityState state,
        List<ChargingAvailabilityItemResponse> charging,
        List<SwapAvailabilityItemResponse> batterySwap
) {
}

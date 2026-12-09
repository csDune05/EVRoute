package com.evroute.charging.domain.model.projection.availability;

import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationServiceAvailability(
        UUID serviceId,
        StationServiceType serviceType,
        StationServiceStatus serviceStatus,
        AvailabilityState state,
        List<ChargingAvailabilityItem> charging,
        List<BatterySwapAvailabilityItem> batterySwap
) {

    public StationServiceAvailability {
        Objects.requireNonNull(serviceId, "serviceId must not be null");
        Objects.requireNonNull(serviceType, "serviceType must not be null");
        Objects.requireNonNull(serviceStatus, "serviceStatus must not be null");
        Objects.requireNonNull(state, "state must not be null");
        charging = charging == null ? List.of() : List.copyOf(charging);
        batterySwap = batterySwap == null ? List.of() : List.copyOf(batterySwap);
    }
}

package com.evroute.routing.domain.model.valueobject;

public record ChargingEstimate(
        double energyAddedKwh,
        double effectiveChargePowerKw,
        double estimatedChargingSeconds
) {
}

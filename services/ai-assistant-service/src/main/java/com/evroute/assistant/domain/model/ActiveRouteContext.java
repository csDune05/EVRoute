package com.evroute.assistant.domain.model;

import com.evroute.assistant.common.model.GeoPoint;

public record ActiveRouteContext(
        GeoPoint origin,
        String originLabel,
        GeoPoint destination,
        String destinationLabel,
        String vehicleProfile,
        String routeObjective,
        Double batteryCapacityKwh,
        Double currentSocPercent,
        Double minArrivalSocPercent,
        Double targetChargeSocPercent,
        Double consumptionKwhPer100Km,
        Double maxVehicleChargePowerKw
) {

    public boolean hasEndpoints() {
        return origin != null && destination != null;
    }

    public boolean hasBatteryProfile() {
        return batteryCapacityKwh != null
                && batteryCapacityKwh > 0.0
                && currentSocPercent != null
                && consumptionKwhPer100Km != null
                && consumptionKwhPer100Km > 0.0;
    }
}

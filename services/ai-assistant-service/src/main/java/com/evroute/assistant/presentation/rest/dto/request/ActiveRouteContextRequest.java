package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

public record ActiveRouteContextRequest(
        @Valid GeoPointRequest origin,
        @Size(max = 160, message = "originLabel tối đa 160 ký tự")
        String originLabel,
        @Valid GeoPointRequest destination,
        @Size(max = 160, message = "destinationLabel tối đa 160 ký tự")
        String destinationLabel,
        @Size(max = 30, message = "vehicleProfile tối đa 30 ký tự")
        String vehicleProfile,
        @Size(max = 30, message = "routeObjective tối đa 30 ký tự")
        String routeObjective,
        Double batteryCapacityKwh,
        Double currentSocPercent,
        Double minArrivalSocPercent,
        Double targetChargeSocPercent,
        Double consumptionKwhPer100Km,
        Double maxVehicleChargePowerKw
) {
}

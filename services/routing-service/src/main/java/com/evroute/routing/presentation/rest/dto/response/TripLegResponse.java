package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết một chặng di chuyển trong hành trình EV")
public record TripLegResponse(
        int legIndex,
        String fromLabel,
        String toLabel,
        double distanceMeters,
        double durationSeconds,
        double energyConsumedKwh,
        double departureSocPercent,
        double arrivalSocPercent,
        GeoJsonLineStringResponse geometry
) {
}

package com.evroute.charging.application.dto;

import com.evroute.charging.domain.model.valueobject.StationImageUploadSpec;

import java.util.Objects;
import java.util.UUID;

public record UploadStationImageCommand(
        UUID stationId,
        StationImageUploadSpec image
) {

    public UploadStationImageCommand {
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(image, "image must not be null");
    }
}

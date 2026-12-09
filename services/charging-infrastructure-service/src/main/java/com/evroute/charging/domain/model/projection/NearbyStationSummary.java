package com.evroute.charging.domain.model.projection;

import com.evroute.charging.common.error.DomainException;

import java.util.Objects;

public record NearbyStationSummary(
        StationSummary station,
        double distanceMeters
) {

    public NearbyStationSummary {
        Objects.requireNonNull(station, "station must not be null");
        if (station.location() == null) {
            throw DomainException.invalidField("location", "trạm nearby bắt buộc phải có tọa độ");
        }
        if (!Double.isFinite(distanceMeters) || distanceMeters < 0.0) {
            throw DomainException.invalidField("distanceMeters", "phải lớn hơn hoặc bằng 0");
        }
    }
}

package com.evroute.charging.domain.model.entity;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Station(
        UUID id,
        UUID dataSourceId,
        Integer administrativeAreaId,
        String name,
        String address,
        GeoPoint location,
        String timezone,
        String phoneNumber,
        String imageUrl,
        StationStatus status,
        List<DailyOpeningHours> openingHours,
        Instant lastVerifiedAt,
        Instant createdAt,
        Instant updatedAt
) {

    public Station {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(dataSourceId, "dataSourceId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(address, "address must not be null");
        Objects.requireNonNull(timezone, "timezone must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        if (status == StationStatus.ACTIVE && location == null) {
            throw DomainException.invalidField(
                    "location",
                    "trạm ở trạng thái ACTIVE bắt buộc phải có tọa độ hợp lệ"
            );
        }

        openingHours = openingHours == null ? List.of() : List.copyOf(openingHours);
    }

    public boolean hasKnownOpeningHours() {
        return openingHours.stream().anyMatch(daily -> !daily.periods().isEmpty());
    }
}

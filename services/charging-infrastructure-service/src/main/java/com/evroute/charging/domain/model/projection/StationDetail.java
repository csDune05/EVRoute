package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record StationDetail(
        StationSummary summary,
        boolean openingHoursKnown,
        List<DailyOpeningHours> openingHours,
        List<StationService> services,
        Instant createdAt
) {

    public StationDetail {
        Objects.requireNonNull(summary, "summary must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        openingHours = openingHours == null ? List.of() : List.copyOf(openingHours);
        services = services == null ? List.of() : List.copyOf(services);
    }
}

package com.evroute.assistant.domain.model;

import java.util.List;

public record RecentStationReference(
        int displayIndex,
        String stationId,
        String name,
        String address,
        Double latitude,
        Double longitude
) {

    public static List<RecentStationReference> emptyList() {
        return List.of();
    }
}

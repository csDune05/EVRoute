package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.constraints.Size;

public record RecentStationReferenceRequest(
        Integer displayIndex,
        @Size(max = 64, message = "stationId tối đa 64 ký tự")
        String stationId,
        @Size(max = 200, message = "name tối đa 200 ký tự")
        String name,
        @Size(max = 300, message = "address tối đa 300 ký tự")
        String address,
        Double latitude,
        Double longitude
) {
}

package com.evroute.assistant.presentation.rest.dto.response;

import java.util.Map;

public record MapActionResponse(
        String type,
        String label,
        Map<String, Object> payload
) {

    public MapActionResponse {
        payload = payload == null ? Map.of() : Map.copyOf(payload);
    }
}


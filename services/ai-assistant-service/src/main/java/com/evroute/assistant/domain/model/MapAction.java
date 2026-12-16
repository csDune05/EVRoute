package com.evroute.assistant.domain.model;

import com.evroute.assistant.domain.enums.MapActionType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record MapAction(
        MapActionType type,
        String label,
        Map<String, Object> payload
) {

    public MapAction {
        payload = payload == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
}

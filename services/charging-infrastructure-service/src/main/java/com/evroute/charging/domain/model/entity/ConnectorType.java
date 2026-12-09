package com.evroute.charging.domain.model.entity;

import java.util.Objects;

public record ConnectorType(
        int id,
        String code,
        String displayName,
        String description
) {

    public ConnectorType {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
    }
}

package com.evroute.charging.domain.model.projection;

import java.util.Objects;

public record ConnectorTypeSummary(String code, String displayName) {

    public ConnectorTypeSummary {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
    }
}

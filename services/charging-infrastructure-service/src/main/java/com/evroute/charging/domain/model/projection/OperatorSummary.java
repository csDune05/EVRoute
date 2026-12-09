package com.evroute.charging.domain.model.projection;

import java.util.Objects;
import java.util.UUID;

public record OperatorSummary(UUID id, String name) {

    public OperatorSummary {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
    }
}

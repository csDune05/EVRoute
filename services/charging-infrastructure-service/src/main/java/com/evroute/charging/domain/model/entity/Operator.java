package com.evroute.charging.domain.model.entity;

import java.util.Objects;
import java.util.UUID;

public record Operator(
        UUID id,
        String name,
        String websiteUrl,
        String phoneNumber
) {

    public Operator {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
    }
}

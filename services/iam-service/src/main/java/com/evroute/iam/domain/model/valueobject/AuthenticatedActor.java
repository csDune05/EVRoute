package com.evroute.iam.domain.model.valueobject;

import com.evroute.iam.domain.enums.UserRole;

import java.util.Objects;
import java.util.UUID;

public record AuthenticatedActor(
        UUID userId,
        String email,
        UserRole role
) {

    public AuthenticatedActor {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(role, "role must not be null");
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}

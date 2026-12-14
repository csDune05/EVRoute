package com.evroute.iam.domain.model.valueobject;

import java.util.Objects;

public record GeneratedRefreshToken(
        String rawToken,
        String tokenHash
) {

    public GeneratedRefreshToken {
        Objects.requireNonNull(rawToken, "rawToken must not be null");
        Objects.requireNonNull(tokenHash, "tokenHash must not be null");
    }
}

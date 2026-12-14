package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.model.valueobject.GeneratedRefreshToken;

import java.time.Duration;

public interface RefreshTokenGeneratorPort {

    GeneratedRefreshToken generate();

    String hashRawToken(String rawToken);

    Duration refreshTokenTtl();
}

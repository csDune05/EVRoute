package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.valueobject.AuthenticatedActor;

import java.time.Instant;
import java.util.Optional;

public interface AccessTokenPort {

    String issueAccessToken(UserAccount account, Instant issuedAt);

    Optional<AuthenticatedActor> parseAndVerify(String accessToken);

    long accessTokenTtlSeconds();
}

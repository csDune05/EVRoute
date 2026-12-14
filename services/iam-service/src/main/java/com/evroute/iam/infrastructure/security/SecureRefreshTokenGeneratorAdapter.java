package com.evroute.iam.infrastructure.security;

import com.evroute.iam.domain.model.valueobject.GeneratedRefreshToken;
import com.evroute.iam.domain.port.out.RefreshTokenGeneratorPort;
import com.evroute.iam.infrastructure.config.IamProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

@Component
public class SecureRefreshTokenGeneratorAdapter implements RefreshTokenGeneratorPort {

    private static final int RANDOM_TOKEN_BYTES = 32;
    private static final String SHA_256 = "SHA-256";

    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration refreshTokenTtl;

    public SecureRefreshTokenGeneratorAdapter(IamProperties properties) {
        this.refreshTokenTtl = properties.jwt().refreshTokenTtl();
    }

    @Override
    public GeneratedRefreshToken generate() {
        byte[] bytes = new byte[RANDOM_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        return new GeneratedRefreshToken(rawToken, hashRawToken(rawToken));
    }

    @Override
    public String hashRawToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance(SHA_256);
            byte[] hashed = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }

    @Override
    public Duration refreshTokenTtl() {
        return refreshTokenTtl;
    }
}

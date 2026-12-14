package com.evroute.iam.application.dto;

public record RefreshSessionCommand(
        String rawRefreshToken,
        String userAgent
) {
}

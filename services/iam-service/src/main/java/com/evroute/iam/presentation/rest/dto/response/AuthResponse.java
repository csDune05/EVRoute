package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Kết quả xác thực gồm Access Token JWT, Refresh Token và thông tin người dùng.")
public record AuthResponse(
        @Schema(example = "Bearer")
        String tokenType,
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        UserProfileResponse user
) {
}

package com.evroute.iam.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu làm mới cặp Access/Refresh Token.")
public record RefreshTokenRequest(
        @NotBlank(message = "refreshToken không được để trống")
        @Size(min = 16, message = "refreshToken không hợp lệ")
        String refreshToken
) {
}

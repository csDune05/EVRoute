package com.evroute.iam.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu đăng xuất và thu hồi refresh token của phiên hiện tại.")
public record LogoutRequest(
        @NotBlank(message = "refreshToken không được để trống")
        @Size(min = 16, message = "refreshToken không hợp lệ")
        String refreshToken
) {
}

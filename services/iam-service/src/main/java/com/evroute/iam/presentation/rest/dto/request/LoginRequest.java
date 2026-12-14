package com.evroute.iam.presentation.rest.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Yêu cầu đăng nhập bằng email và mật khẩu.")
public record LoginRequest(
        @NotBlank(message = "email không được để trống")
        @Email(message = "định dạng email không hợp lệ")
        @Schema(example = "driver@evroute.vn")
        String email,

        @NotBlank(message = "mật khẩu không được để trống")
        @Schema(example = "MatKhauAnToan123")
        String password
) {
}

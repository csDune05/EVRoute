package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.common.constants.IamDefaults;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu đổi mật khẩu tài khoản hiện tại.")
public record ChangePasswordRequest(
        @NotBlank(message = "mật khẩu hiện tại không được để trống")
        String currentPassword,

        @NotBlank(message = "mật khẩu mới không được để trống")
        @Size(
                min = IamDefaults.MIN_PASSWORD_LENGTH,
                max = IamDefaults.MAX_PASSWORD_LENGTH,
                message = "mật khẩu mới phải từ 8 đến 100 ký tự"
        )
        String newPassword
) {
}

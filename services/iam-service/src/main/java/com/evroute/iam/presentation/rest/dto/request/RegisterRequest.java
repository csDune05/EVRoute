package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.common.constants.IamDefaults;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu đăng ký tài khoản người dùng mới.")
public record RegisterRequest(
        @NotBlank(message = "email không được để trống")
        @Email(message = "định dạng email không hợp lệ")
        @Size(max = IamDefaults.MAX_EMAIL_LENGTH, message = "email quá dài")
        @Schema(example = "driver@evroute.vn")
        String email,

        @NotBlank(message = "mật khẩu không được để trống")
        @Size(
                min = IamDefaults.MIN_PASSWORD_LENGTH,
                max = IamDefaults.MAX_PASSWORD_LENGTH,
                message = "mật khẩu phải từ 8 đến 100 ký tự"
        )
        @Schema(example = "MatKhauAnToan123")
        String password,

        @NotBlank(message = "họ và tên không được để trống")
        @Size(min = 2, max = IamDefaults.MAX_FULL_NAME_LENGTH, message = "họ và tên phải từ 2 đến 120 ký tự")
        @Schema(example = "Nguyễn Văn A")
        String fullName,

        @Size(max = IamDefaults.MAX_PHONE_NUMBER_LENGTH, message = "số điện thoại tối đa 20 ký tự")
        @Schema(example = "0912345678", nullable = true)
        String phoneNumber
) {
}

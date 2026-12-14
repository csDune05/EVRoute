package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.common.constants.IamDefaults;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Yêu cầu cập nhật thông tin hồ sơ cá nhân.")
public record UpdateProfileRequest(
        @NotBlank(message = "họ và tên không được để trống")
        @Size(min = 2, max = IamDefaults.MAX_FULL_NAME_LENGTH, message = "họ và tên phải từ 2 đến 120 ký tự")
        @Schema(example = "Nguyễn Văn B")
        String fullName,

        @Size(max = IamDefaults.MAX_PHONE_NUMBER_LENGTH, message = "số điện thoại tối đa 20 ký tự")
        @Schema(example = "0987654321", nullable = true)
        String phoneNumber
) {
}

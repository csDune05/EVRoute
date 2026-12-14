package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.domain.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu thay đổi trạng thái hoạt động của tài khoản.")
public record UpdateUserStatusRequest(
        @NotNull(message = "trạng thái tài khoản không được để trống")
        @Schema(example = "LOCKED")
        UserStatus status
) {
}

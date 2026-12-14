package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.domain.enums.UserRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu thay đổi vai trò của tài khoản.")
public record UpdateUserRoleRequest(
        @NotNull(message = "vai trò không được để trống")
        @Schema(example = "ADMIN")
        UserRole role
) {
}

package com.evroute.iam.presentation.rest.dto.response;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Thông tin hồ sơ người dùng EVRoute.")
public record UserProfileResponse(
        UUID id,
        String email,
        String fullName,
        String phoneNumber,
        UserRole role,
        UserStatus status,
        Instant lastLoginAt,
        Instant createdAt,
        Instant updatedAt
) {
}

package com.evroute.iam.application.dto;

import com.evroute.iam.domain.enums.UserRole;

import java.util.UUID;

public record UpdateUserRoleCommand(
        UUID actorUserId,
        UUID targetUserId,
        UserRole role
) {
}

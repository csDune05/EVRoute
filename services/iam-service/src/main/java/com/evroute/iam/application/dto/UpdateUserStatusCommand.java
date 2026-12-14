package com.evroute.iam.application.dto;

import com.evroute.iam.domain.enums.UserStatus;

import java.util.UUID;

public record UpdateUserStatusCommand(
        UUID actorUserId,
        UUID targetUserId,
        UserStatus status
) {
}

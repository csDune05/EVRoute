package com.evroute.iam.application.dto;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;

public record SearchAdminUsersQuery(
        String keyword,
        UserRole role,
        UserStatus status,
        int page,
        int size
) {
}

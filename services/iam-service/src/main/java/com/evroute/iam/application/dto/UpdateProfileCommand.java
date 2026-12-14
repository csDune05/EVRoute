package com.evroute.iam.application.dto;

import java.util.UUID;

public record UpdateProfileCommand(
        UUID userId,
        String fullName,
        String phoneNumber
) {
}

package com.evroute.iam.application.dto;

public record BootstrapAdminCommand(
        String email,
        String rawPassword,
        String fullName
) {
}

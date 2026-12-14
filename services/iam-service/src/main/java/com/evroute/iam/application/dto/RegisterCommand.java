package com.evroute.iam.application.dto;

public record RegisterCommand(
        String email,
        String rawPassword,
        String fullName,
        String phoneNumber,
        String userAgent
) {
}

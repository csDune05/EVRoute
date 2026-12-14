package com.evroute.iam.application.dto;

public record LoginCommand(
        String email,
        String rawPassword,
        String userAgent
) {
}

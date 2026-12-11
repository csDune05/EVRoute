package com.evroute.charging.presentation.rest.dto.response;

import java.util.UUID;

public record OperatorResponse(
        UUID id,
        String name,
        String websiteUrl,
        String phoneNumber
) {
}

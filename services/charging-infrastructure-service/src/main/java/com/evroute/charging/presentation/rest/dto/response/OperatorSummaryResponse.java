package com.evroute.charging.presentation.rest.dto.response;

import java.util.UUID;

public record OperatorSummaryResponse(
        UUID id,
        String name
) {
}

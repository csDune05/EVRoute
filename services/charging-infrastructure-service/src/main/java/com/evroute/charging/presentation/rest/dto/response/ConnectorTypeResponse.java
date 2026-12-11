package com.evroute.charging.presentation.rest.dto.response;

public record ConnectorTypeResponse(
        int id,
        String code,
        String displayName,
        String description
) {
}

package com.evroute.charging.presentation.rest.dto;

public record ConnectorTypeResponse(
        int id,
        String code,
        String displayName,
        String description
) {
}

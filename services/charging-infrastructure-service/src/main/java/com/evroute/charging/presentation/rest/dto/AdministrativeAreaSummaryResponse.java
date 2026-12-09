package com.evroute.charging.presentation.rest.dto;

public record AdministrativeAreaSummaryResponse(
        int id,
        String code,
        String name,
        String cityName,
        String areaType
) {
}

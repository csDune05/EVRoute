package com.evroute.charging.presentation.rest.dto.response;

public record AdministrativeAreaSummaryResponse(
        int id,
        String code,
        String name,
        String cityName,
        String areaType
) {
}

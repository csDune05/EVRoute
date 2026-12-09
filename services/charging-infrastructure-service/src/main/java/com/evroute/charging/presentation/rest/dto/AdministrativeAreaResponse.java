package com.evroute.charging.presentation.rest.dto;

public record AdministrativeAreaResponse(
        int id,
        String code,
        String name,
        String cityName,
        String areaType,
        boolean active
) {
}

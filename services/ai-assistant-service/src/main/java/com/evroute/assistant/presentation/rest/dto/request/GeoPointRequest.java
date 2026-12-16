package com.evroute.assistant.presentation.rest.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record GeoPointRequest(
        @NotNull(message = "vĩ độ là bắt buộc")
        @DecimalMin(value = "-90.0", message = "vĩ độ phải nằm trong [-90, 90]")
        @DecimalMax(value = "90.0", message = "vĩ độ phải nằm trong [-90, 90]")
        Double latitude,

        @NotNull(message = "kinh độ là bắt buộc")
        @DecimalMin(value = "-180.0", message = "kinh độ phải nằm trong [-180, 180]")
        @DecimalMax(value = "180.0", message = "kinh độ phải nằm trong [-180, 180]")
        Double longitude
) {
}


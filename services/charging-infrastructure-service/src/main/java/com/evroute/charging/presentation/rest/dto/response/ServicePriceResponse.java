package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.ServicePriceType;

import java.time.Instant;
import java.util.UUID;

public record ServicePriceResponse(
        UUID id,
        ServicePriceType priceType,
        MoneyResponse money,
        String startTime,
        String endTime,
        String description,
        Instant updatedAt
) {
}

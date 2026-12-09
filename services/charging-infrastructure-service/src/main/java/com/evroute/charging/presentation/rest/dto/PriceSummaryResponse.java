package com.evroute.charging.presentation.rest.dto;

import com.evroute.charging.domain.enums.ServicePriceType;

public record PriceSummaryResponse(
        ServicePriceType priceType,
        MoneyResponse money
) {
}

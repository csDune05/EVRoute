package com.evroute.charging.presentation.rest.dto;

import java.math.BigDecimal;

public record MoneyResponse(
        BigDecimal amount,
        String currency
) {
}

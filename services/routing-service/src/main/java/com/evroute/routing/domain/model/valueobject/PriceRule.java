package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.domain.enums.ServicePriceType;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.Objects;

public record PriceRule(
        ServicePriceType priceType,
        BigDecimal amount,
        String currency,
        LocalTime startTime,
        LocalTime endTime
) {

    public PriceRule {
        Objects.requireNonNull(priceType, "priceType must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
    }
}

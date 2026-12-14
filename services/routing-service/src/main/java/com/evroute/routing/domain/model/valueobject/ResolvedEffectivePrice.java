package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.domain.enums.ServicePriceType;

import java.math.BigDecimal;
import java.util.Objects;

public record ResolvedEffectivePrice(
        ServicePriceType priceType,
        BigDecimal amount,
        String currency
) {

    public ResolvedEffectivePrice {
        Objects.requireNonNull(priceType, "priceType must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
    }
}

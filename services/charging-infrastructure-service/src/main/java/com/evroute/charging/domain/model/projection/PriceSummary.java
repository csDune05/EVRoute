package com.evroute.charging.domain.model.projection;

import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.model.valueobject.Money;

import java.util.Objects;

public record PriceSummary(ServicePriceType priceType, Money money) {

    public PriceSummary {
        Objects.requireNonNull(priceType, "priceType must not be null");
        Objects.requireNonNull(money, "money must not be null");
    }
}

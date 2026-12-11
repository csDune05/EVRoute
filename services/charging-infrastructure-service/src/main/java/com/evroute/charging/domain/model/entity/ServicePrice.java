package com.evroute.charging.domain.model.entity;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.model.valueobject.Money;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Objects;
import java.util.UUID;

public record ServicePrice(
        UUID id,
        ServicePriceType priceType,
        Money money,
        LocalTime startTime,
        LocalTime endTime,
        String description,
        Instant updatedAt
) {

    public ServicePrice {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(priceType, "priceType must not be null");
        Objects.requireNonNull(money, "money must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        if ((startTime == null) != (endTime == null)) {
            throw DomainException.invalidField(
                    "servicePrice",
                    "startTime và endTime phải cùng null hoặc cùng khác null"
            );
        }
    }
}

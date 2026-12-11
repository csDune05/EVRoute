package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.valueobject.Money;

import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class EffectivePriceResolver {

    public List<PriceSummary> summarizeEffectivePrices(
            List<ServicePrice> prices,
            String timezone,
            Instant evaluationTime
    ) {
        Objects.requireNonNull(evaluationTime, "evaluationTime must not be null");
        if (prices == null || prices.isEmpty()) {
            return List.of();
        }

        LocalTime localTime = evaluationTime
                .atZone(OpeningHoursEvaluator.resolveZoneId(timezone))
                .toLocalTime();

        Map<ServicePriceType, Money> lowestByType = new EnumMap<>(ServicePriceType.class);
        for (ServicePrice price : prices) {
            if (price != null && isEffectiveAt(price, localTime)) {
                Money current = lowestByType.get(price.priceType());
                if (current == null || price.money().amount().compareTo(current.amount()) < 0) {
                    lowestByType.put(price.priceType(), price.money());
                }
            }
        }

        List<PriceSummary> summaries = new ArrayList<>(lowestByType.size());
        for (Map.Entry<ServicePriceType, Money> entry : lowestByType.entrySet()) {
            summaries.add(new PriceSummary(entry.getKey(), entry.getValue()));
        }

        return List.copyOf(summaries);
    }

    public boolean isEffectiveAt(ServicePrice price, LocalTime localTime) {
        Objects.requireNonNull(price, "price must not be null");
        Objects.requireNonNull(localTime, "localTime must not be null");

        LocalTime start = price.startTime();
        LocalTime end = price.endTime();

        if (start == null || end == null || start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !localTime.isBefore(start) && localTime.isBefore(end);
        }

        return !localTime.isBefore(start) || localTime.isBefore(end);
    }
}

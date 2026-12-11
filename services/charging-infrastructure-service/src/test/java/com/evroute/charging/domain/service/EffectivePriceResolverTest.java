package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.valueobject.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EffectivePriceResolverTest {

    private static final String HANOI_TZ = "Asia/Ho_Chi_Minh";
    private static final Instant UPDATED_AT = Instant.parse("2026-12-01T00:00:00Z");

    private final EffectivePriceResolver resolver = new EffectivePriceResolver();

    @Test
    void summarizeEffectivePrices_shouldMatchOvernightWindowAfterMidnight() {
        ServicePrice daytime = price(ServicePriceType.PER_KWH, "4500", LocalTime.of(6, 0), LocalTime.of(22, 0));
        ServicePrice overnight = price(ServicePriceType.PER_KWH, "3200", LocalTime.of(22, 0), LocalTime.of(6, 0));

        List<PriceSummary> result = resolver.summarizeEffectivePrices(
                List.of(daytime, overnight),
                HANOI_TZ,
                Instant.parse("2026-11-30T19:30:00Z")
        );

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().priceType()).isEqualTo(ServicePriceType.PER_KWH);
        assertThat(result.getFirst().money().amount()).isEqualByComparingTo("3200");
    }

    @Test
    void summarizeEffectivePrices_shouldPickLowestEffectiveAmountPerPriceType() {
        ServicePrice operatorA = price(ServicePriceType.PER_KWH, "3858.00", null, null);
        ServicePrice operatorB = price(ServicePriceType.PER_KWH, "3500.00", LocalTime.of(8, 0), LocalTime.of(18, 0));
        ServicePrice idleFee = price(ServicePriceType.IDLE_FEE, "1000.00", null, null);

        List<PriceSummary> result = resolver.summarizeEffectivePrices(
                List.of(operatorA, operatorB, idleFee),
                HANOI_TZ,
                Instant.parse("2026-12-01T03:00:00Z")
        );

        assertThat(result).hasSize(2);
        assertThat(result.get(0).priceType()).isEqualTo(ServicePriceType.PER_KWH);
        assertThat(result.get(0).money().amount()).isEqualByComparingTo("3500");
        assertThat(result.get(1).priceType()).isEqualTo(ServicePriceType.IDLE_FEE);
        assertThat(result.get(1).money().amount()).isEqualByComparingTo("1000");
    }

    @Test
    void summarizeEffectivePrices_shouldReturnEmpty_whenNoWindowMatches() {
        ServicePrice peakOnly = price(ServicePriceType.PER_KWH, "4800", LocalTime.of(17, 0), LocalTime.of(20, 0));

        List<PriceSummary> result = resolver.summarizeEffectivePrices(
                List.of(peakOnly),
                HANOI_TZ,
                Instant.parse("2026-12-01T03:00:00Z")
        );

        assertThat(result).isEmpty();
    }

    private static ServicePrice price(ServicePriceType type, String amount, LocalTime start, LocalTime end) {
        return new ServicePrice(
                UUID.randomUUID(),
                type,
                new Money(new BigDecimal(amount), "VND"),
                start,
                end,
                null,
                UPDATED_AT
        );
    }
}

package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;

import java.math.BigDecimal;
import java.util.Locale;

public record Money(BigDecimal amount, String currency) {

    private static final int CURRENCY_LENGTH = 3;

    public Money {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.invalidField("amount", "phải lớn hơn hoặc bằng 0");
        }
        if (currency == null || currency.trim().length() != CURRENCY_LENGTH) {
            throw DomainException.invalidField("currency", "mã tiền tệ phải gồm đúng 3 ký tự");
        }

        currency = currency.trim().toUpperCase(Locale.ROOT);
    }
}

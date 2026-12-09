package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;

public record ListOperatorsQuery(String prefixQuery) {

    public ListOperatorsQuery {
        if (prefixQuery != null) {
            String trimmed = prefixQuery.trim();
            if (trimmed.length() < ChargingQueryLimits.MIN_OPERATOR_QUERY_LENGTH
                    || trimmed.length() > ChargingQueryLimits.MAX_OPERATOR_QUERY_LENGTH) {
                throw DomainException.invalidField(
                        "q",
                        "độ dài tiền tố tìm kiếm phải nằm trong khoảng [1, 100] ký tự"
                );
            }
            prefixQuery = trimmed;
        }
    }
}

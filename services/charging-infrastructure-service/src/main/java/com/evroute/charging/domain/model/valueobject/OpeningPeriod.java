package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.OpeningPeriodType;

import java.time.LocalTime;
import java.util.Objects;

public record OpeningPeriod(
        int periodNumber,
        OpeningPeriodType type,
        LocalTime opensAt,
        LocalTime closesAt
) {

    public OpeningPeriod {
        Objects.requireNonNull(type, "type must not be null");

        if (periodNumber < 1) {
            throw DomainException.invalidField("periodNumber", "phải lớn hơn hoặc bằng 1");
        }

        if (type == OpeningPeriodType.TIME_RANGE) {
            if (opensAt == null || closesAt == null || opensAt.equals(closesAt)) {
                throw DomainException.invalidField(
                        "openingPeriod",
                        "TIME_RANGE yêu cầu opensAt và closesAt khác nhau và không được null"
                );
            }
        } else if (opensAt != null || closesAt != null) {
            throw DomainException.invalidField(
                    "openingPeriod",
                    "OPEN_24_HOURS và CLOSED không được có opensAt/closesAt"
            );
        }
    }
}

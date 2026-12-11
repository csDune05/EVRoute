package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.SortDirection;
import com.evroute.charging.domain.enums.StationSortField;

import java.util.Objects;

public record StationSort(
        StationSortField field,
        SortDirection direction
) {

    public static final StationSort DEFAULT = new StationSort(StationSortField.NAME, SortDirection.ASC);

    public StationSort {
        Objects.requireNonNull(field, "field must not be null");
        Objects.requireNonNull(direction, "direction must not be null");
    }

    public static StationSort parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }

        return switch (raw.trim()) {
            case "name,asc" -> new StationSort(StationSortField.NAME, SortDirection.ASC);
            case "name,desc" -> new StationSort(StationSortField.NAME, SortDirection.DESC);
            case "maxPowerKw,desc" -> new StationSort(StationSortField.MAX_POWER_KW, SortDirection.DESC);
            case "maxPowerKw,asc" -> new StationSort(StationSortField.MAX_POWER_KW, SortDirection.ASC);
            case "updatedAt,desc" -> new StationSort(StationSortField.UPDATED_AT, SortDirection.DESC);
            case "updatedAt,asc" -> new StationSort(StationSortField.UPDATED_AT, SortDirection.ASC);
            default -> throw DomainException.invalidField(
                    "sort",
                    "giá trị sort không được hỗ trợ: " + raw
            );
        };
    }
}

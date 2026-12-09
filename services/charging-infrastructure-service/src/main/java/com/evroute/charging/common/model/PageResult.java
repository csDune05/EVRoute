package com.evroute.charging.common.model;

import java.util.List;
import java.util.Objects;

public record PageResult<T>(List<T> items, PageMetadata page) {

    public PageResult {
        items = items == null ? List.of() : List.copyOf(items);
        Objects.requireNonNull(page, "page must not be null");
    }
}

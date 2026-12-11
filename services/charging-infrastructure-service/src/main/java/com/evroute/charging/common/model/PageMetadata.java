package com.evroute.charging.common.model;

import com.evroute.charging.common.error.DomainException;

public record PageMetadata(
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public PageMetadata {
        if (page < 0) {
            throw DomainException.invalidField("page", "phải lớn hơn hoặc bằng 0");
        }
        if (size < 1) {
            throw DomainException.invalidField("size", "phải lớn hơn hoặc bằng 1");
        }
        if (totalElements < 0) {
            throw DomainException.invalidField("totalElements", "không được âm");
        }
    }

    public static PageMetadata of(int page, int size, long totalElements) {
        int totalPages = totalElements == 0 ? 0 : (int) ((totalElements + size - 1) / size);
        boolean first = page == 0;
        boolean last = totalPages == 0 || page >= totalPages - 1;

        return new PageMetadata(page, size, totalElements, totalPages, first, last);
    }
}

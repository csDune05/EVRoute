package com.evroute.iam.common.model;

public record PageMetadata(
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static PageMetadata of(int page, int size, long totalElements) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, size);
        int totalPages = totalElements <= 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);
        boolean first = safePage <= 1;
        boolean last = totalPages == 0 || safePage >= totalPages;

        return new PageMetadata(safePage, safeSize, Math.max(0, totalElements), totalPages, first, last);
    }
}

package com.evroute.charging.presentation.rest.dto;

import com.evroute.charging.common.model.PageMetadata;

public record PageMetadataResponse(
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static PageMetadataResponse from(PageMetadata metadata) {
        return new PageMetadataResponse(
                metadata.page(),
                metadata.size(),
                metadata.totalElements(),
                metadata.totalPages(),
                metadata.first(),
                metadata.last()
        );
    }
}

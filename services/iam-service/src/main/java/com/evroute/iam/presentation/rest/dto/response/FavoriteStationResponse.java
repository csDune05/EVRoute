package com.evroute.iam.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Trạm sạc yêu thích đã được người dùng lưu.")
public record FavoriteStationResponse(
        UUID stationId,
        String note,
        Instant createdAt
) {
}

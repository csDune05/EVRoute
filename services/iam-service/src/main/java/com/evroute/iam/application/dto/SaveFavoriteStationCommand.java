package com.evroute.iam.application.dto;

import java.util.UUID;

public record SaveFavoriteStationCommand(
        UUID userId,
        UUID stationId,
        String note
) {
}

package com.evroute.iam.domain.model.entity;

import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record FavoriteStation(
        UUID userId,
        UUID stationId,
        String note,
        Instant createdAt
) {

    public FavoriteStation {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(stationId, "stationId must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        if (note == null || note.isBlank()) {
            note = null;
        } else {
            note = note.trim();
            if (note.length() > IamDefaults.MAX_FAVORITE_NOTE_LENGTH) {
                throw DomainException.invalidField(
                        "note",
                        "ghi chú vượt quá độ dài tối đa " + IamDefaults.MAX_FAVORITE_NOTE_LENGTH + " ký tự"
                );
            }
        }
    }
}

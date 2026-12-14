package com.evroute.iam.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserFavoriteStationId implements Serializable {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    public UserFavoriteStationId(UUID userId, UUID stationId) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.stationId = Objects.requireNonNull(stationId, "stationId must not be null");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserFavoriteStationId other)) {
            return false;
        }

        return Objects.equals(userId, other.userId) && Objects.equals(stationId, other.stationId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, stationId);
    }
}

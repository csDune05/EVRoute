package com.evroute.iam.infrastructure.persistence.entity;

import com.evroute.iam.domain.model.entity.FavoriteStation;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "user_favorite_stations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserFavoriteStationJpaEntity {

    @EmbeddedId
    private UserFavoriteStationId id;

    @Column(name = "note", length = 200)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static UserFavoriteStationJpaEntity fromDomain(FavoriteStation favorite) {
        UserFavoriteStationJpaEntity entity = new UserFavoriteStationJpaEntity();
        entity.id = new UserFavoriteStationId(favorite.userId(), favorite.stationId());
        entity.note = favorite.note();
        entity.createdAt = favorite.createdAt();

        return entity;
    }

    public FavoriteStation toDomain() {
        return new FavoriteStation(id.getUserId(), id.getStationId(), note, createdAt);
    }
}

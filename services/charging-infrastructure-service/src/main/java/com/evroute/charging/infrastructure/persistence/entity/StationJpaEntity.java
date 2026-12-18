package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.domain.enums.StationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StationJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "data_source_id", nullable = false)
    private UUID dataSourceId;

    @Column(name = "administrative_area_id")
    private Short administrativeAreaId;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "address_text", nullable = false, columnDefinition = "text")
    private String addressText;

    @Column(name = "latitude", precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 11, scale = 8)
    private BigDecimal longitude;

    @Column(name = "timezone", nullable = false, length = 50)
    private String timezone;

    @Column(name = "phone_number", length = 30)
    private String phoneNumber;

    @Column(name = "image_url", columnDefinition = "text")
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false, columnDefinition = "station_status")
    private StationStatus status;

    @Column(name = "bookable", nullable = false)
    private boolean bookable;

    @Column(name = "last_verified_at")
    private Instant lastVerifiedAt;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static StationJpaEntity create(
            UUID id,
            UUID dataSourceId,
            Short administrativeAreaId,
            String name,
            String addressText,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone,
            String phoneNumber,
            String imageUrl,
            StationStatus status,
            boolean bookable,
            Instant lastVerifiedAt,
            String note,
            Instant now
    ) {
        StationJpaEntity entity = new StationJpaEntity();
        entity.id = id;
        entity.dataSourceId = dataSourceId;
        entity.administrativeAreaId = administrativeAreaId;
        entity.name = name;
        entity.addressText = addressText;
        entity.latitude = latitude;
        entity.longitude = longitude;
        entity.timezone = timezone;
        entity.phoneNumber = phoneNumber;
        entity.imageUrl = imageUrl;
        entity.status = status;
        entity.bookable = bookable;
        entity.lastVerifiedAt = lastVerifiedAt;
        entity.note = note;
        entity.createdAt = now;
        entity.updatedAt = now;

        return entity;
    }

    public void updateProfile(
            UUID dataSourceId,
            Short administrativeAreaId,
            String name,
            String addressText,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone,
            String phoneNumber,
            String imageUrl,
            StationStatus status,
            boolean bookable,
            Instant lastVerifiedAt,
            String note,
            Instant now
    ) {
        this.dataSourceId = dataSourceId;
        this.administrativeAreaId = administrativeAreaId;
        this.name = name;
        this.addressText = addressText;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezone = timezone;
        this.phoneNumber = phoneNumber;
        this.imageUrl = imageUrl;
        this.status = status;
        this.bookable = bookable;
        this.lastVerifiedAt = lastVerifiedAt;
        this.note = note;
        this.updatedAt = now;
    }

    public void updateImageUrl(String imageUrl, Instant now) {
        this.imageUrl = imageUrl;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        this.status = StationStatus.INACTIVE;
        this.updatedAt = now;
    }
}

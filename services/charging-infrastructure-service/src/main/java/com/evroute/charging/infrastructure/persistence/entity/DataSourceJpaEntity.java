package com.evroute.charging.infrastructure.persistence.entity;

import com.evroute.charging.domain.enums.DataSourceType;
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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "data_sources")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DataSourceJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "source_type", nullable = false, columnDefinition = "data_source_type")
    private DataSourceType sourceType;

    @Column(name = "base_url", columnDefinition = "text")
    private String baseUrl;

    @Column(name = "collection_method", length = 50)
    private String collectionMethod;

    @Column(name = "available_data", columnDefinition = "text")
    private String availableData;

    @Column(name = "last_checked_at")
    private Instant lastCheckedAt;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Column(name = "note", columnDefinition = "text")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static DataSourceJpaEntity createManual(UUID id, String name, Instant now) {
        DataSourceJpaEntity entity = new DataSourceJpaEntity();
        entity.id = id;
        entity.name = name;
        entity.sourceType = DataSourceType.MANUAL;
        entity.collectionMethod = "ADMIN_API";
        entity.active = true;
        entity.createdAt = now;
        entity.updatedAt = now;

        return entity;
    }
}

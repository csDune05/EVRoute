package com.evroute.charging.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "administrative_areas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdministrativeAreaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Short id;

    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "city_name", nullable = false, length = 100)
    private String cityName;

    @Column(name = "area_type", length = 30)
    private String areaType;

    @Column(name = "is_active", nullable = false)
    private boolean active;
}

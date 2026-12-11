package com.evroute.routing.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "vehicle_profile", schema = "routing")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VehicleProfileJpaEntity {

    @Id
    @Column(name = "vehicle_profile_id", nullable = false)
    private Short id;

    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "is_active", nullable = false)
    private boolean active;
}

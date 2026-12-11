package com.evroute.routing.infrastructure.persistence.adapter;

import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.infrastructure.persistence.entity.VehicleProfileJpaEntity;
import com.evroute.routing.infrastructure.persistence.repository.VehicleProfileJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class VehicleProfilePersistenceAdapter implements VehicleProfileQueryPort {

    private final VehicleProfileJpaRepository vehicleProfileJpaRepository;

    @Override
    public List<VehicleProfile> findActiveProfiles() {
        return vehicleProfileJpaRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(VehicleProfilePersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<VehicleProfile> findActiveByCode(VehicleProfileCode code) {
        return vehicleProfileJpaRepository.findByCodeAndActiveTrue(code.name())
                .map(VehicleProfilePersistenceAdapter::toDomain);
    }

    private static VehicleProfile toDomain(VehicleProfileJpaEntity entity) {
        return new VehicleProfile(
                entity.getId(),
                VehicleProfileCode.fromCode(entity.getCode()),
                entity.getName(),
                entity.isActive()
        );
    }
}

package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import com.evroute.iam.infrastructure.persistence.entity.UserVehicleJpaEntity;
import com.evroute.iam.infrastructure.persistence.repository.UserVehicleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserVehiclePersistenceAdapter implements UserVehiclePort {

    private final UserVehicleJpaRepository userVehicleJpaRepository;

    @Override
    public List<UserVehicle> findAllByUserId(UUID userId) {
        return userVehicleJpaRepository.findByUserIdOrderByDefaultVehicleDescCreatedAtAsc(userId).stream()
                .map(UserVehicleJpaEntity::toDomain)
                .toList();
    }

    @Override
    public Optional<UserVehicle> findByIdAndUserId(UUID vehicleId, UUID userId) {
        return userVehicleJpaRepository.findByIdAndUserId(vehicleId, userId)
                .map(UserVehicleJpaEntity::toDomain);
    }

    @Override
    public void clearDefaultByUserId(UUID userId) {
        userVehicleJpaRepository.clearDefaultByUserId(userId);
    }

    @Override
    public UserVehicle save(UserVehicle vehicle) {
        UserVehicleJpaEntity saved = userVehicleJpaRepository.save(UserVehicleJpaEntity.fromDomain(vehicle));

        return saved.toDomain();
    }

    @Override
    public void deleteByIdAndUserId(UUID vehicleId, UUID userId) {
        userVehicleJpaRepository.deleteByIdAndUserId(vehicleId, userId);
    }
}

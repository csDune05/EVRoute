package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.model.entity.UserVehicle;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserVehiclePort {

    List<UserVehicle> findAllByUserId(UUID userId);

    Optional<UserVehicle> findByIdAndUserId(UUID vehicleId, UUID userId);

    void clearDefaultByUserId(UUID userId);

    UserVehicle save(UserVehicle vehicle);

    void deleteByIdAndUserId(UUID vehicleId, UUID userId);
}

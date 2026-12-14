package com.evroute.iam.application.usecase;

import com.evroute.iam.domain.model.entity.UserVehicle;

import java.util.List;
import java.util.UUID;

public interface ListMyVehiclesUseCase {

    List<UserVehicle> execute(UUID userId);
}

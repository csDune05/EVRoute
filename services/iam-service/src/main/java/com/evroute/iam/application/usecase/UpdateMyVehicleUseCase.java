package com.evroute.iam.application.usecase;

import com.evroute.iam.application.dto.UpsertUserVehicleCommand;
import com.evroute.iam.domain.model.entity.UserVehicle;

public interface UpdateMyVehicleUseCase {

    UserVehicle execute(UpsertUserVehicleCommand command);
}

package com.evroute.routing.application.usecase;

import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.domain.model.entity.EvTripPlan;

public interface PlanEvTripUseCase {

    EvTripPlan execute(PlanEvTripCommand command);
}

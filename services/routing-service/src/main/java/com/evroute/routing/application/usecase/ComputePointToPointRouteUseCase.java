package com.evroute.routing.application.usecase;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.domain.model.entity.PointToPointRoute;

public interface ComputePointToPointRouteUseCase {

    PointToPointRoute execute(ComputePointToPointRouteCommand command);
}

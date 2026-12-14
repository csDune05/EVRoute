package com.evroute.routing.application.usecase;

import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;

public interface FindRouteToBestStationUseCase {

    BestStationRouteResult execute(FindBestStationRouteCommand command);
}

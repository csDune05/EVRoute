package com.evroute.routing.application.usecase;

import com.evroute.routing.application.dto.FindCorridorStationsCommand;
import com.evroute.routing.domain.model.entity.CorridorStationsResult;

public interface FindCorridorStationsUseCase {

    CorridorStationsResult execute(FindCorridorStationsCommand command);
}

package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;

public interface GetStationDensityUseCase {

    StationDensityGrid execute(GetStationDensityQuery query);
}

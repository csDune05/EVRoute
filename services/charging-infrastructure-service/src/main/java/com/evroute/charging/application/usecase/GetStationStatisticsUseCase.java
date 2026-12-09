package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;

public interface GetStationStatisticsUseCase {

    StationStatistics execute(GetStationStatisticsQuery query);
}

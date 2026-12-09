package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;

public interface FindNearbyStationsUseCase {

    PageResult<NearbyStationSummary> execute(FindNearbyStationsQuery query);
}

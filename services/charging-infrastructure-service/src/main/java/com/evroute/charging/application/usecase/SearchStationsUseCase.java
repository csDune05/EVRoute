package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.StationSummary;

public interface SearchStationsUseCase {

    PageResult<StationSummary> execute(SearchStationsQuery query);
}

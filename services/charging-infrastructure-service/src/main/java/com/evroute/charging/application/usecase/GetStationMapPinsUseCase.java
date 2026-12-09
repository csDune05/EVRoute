package com.evroute.charging.application.usecase;

import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.domain.model.projection.StationMapPinResult;

public interface GetStationMapPinsUseCase {

    StationMapPinResult execute(GetStationMapPinsQuery query);
}

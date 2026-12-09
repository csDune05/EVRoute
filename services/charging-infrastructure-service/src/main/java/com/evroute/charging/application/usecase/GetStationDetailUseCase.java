package com.evroute.charging.application.usecase;

import com.evroute.charging.domain.model.projection.StationDetail;

import java.util.UUID;

public interface GetStationDetailUseCase {

    StationDetail execute(UUID stationId);
}

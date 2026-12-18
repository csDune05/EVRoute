package com.evroute.charging.application.usecase;

import com.evroute.charging.domain.model.projection.StationBookingSnapshot;

import java.util.UUID;

public interface GetStationBookingSnapshotUseCase {

    StationBookingSnapshot execute(UUID stationId);
}

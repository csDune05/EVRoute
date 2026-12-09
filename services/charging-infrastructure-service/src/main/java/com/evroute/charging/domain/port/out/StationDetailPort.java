package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface StationDetailPort {

    Optional<StationDetail> findStationDetailById(UUID stationId, Instant evaluationTime);

    Optional<StationAvailability> findStationAvailabilityById(UUID stationId, Instant evaluationTime);
}

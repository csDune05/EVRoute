package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface StationWritePort {

    UUID createStation(StationWriteSpec spec, Instant now);

    boolean updateStation(UUID stationId, StationWriteSpec spec, Instant now);

    boolean deactivateStation(UUID stationId, Instant now);

    boolean updateStationAvailability(UUID stationId, StationAvailabilityPatchSpec patch, Instant now);

    Optional<StationImageSnapshot> findStationImageSnapshot(UUID stationId);

    boolean updateStationImageUrl(UUID stationId, String imageUrl, Instant now);

    boolean isCoordinateConfidenceLow(UUID stationId);
}

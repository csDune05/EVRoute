package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.model.valueobject.StationWriteSpec;

import java.time.Instant;
import java.util.UUID;

public interface StationWritePort {

    UUID createStation(StationWriteSpec spec, Instant now);

    boolean updateStation(UUID stationId, StationWriteSpec spec, Instant now);

    boolean deactivateStation(UUID stationId, Instant now);
}

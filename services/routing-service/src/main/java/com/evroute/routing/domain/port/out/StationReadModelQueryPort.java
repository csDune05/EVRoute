package com.evroute.routing.domain.port.out;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;

import java.util.List;
import java.util.UUID;

public interface StationReadModelQueryPort {

    List<StationReadCandidate> findCandidatesWithinRadius(
            GeoPoint origin,
            VehicleProfileCode vehicleProfile,
            int searchRadiusMeters,
            StationCandidateFilter filter,
            int maxCandidates
    );

    List<StationReadCandidate> findCandidatesAlongCorridor(
            GeoLineString corridorLine,
            VehicleProfileCode vehicleProfile,
            int corridorBufferMeters,
            StationCandidateFilter filter,
            int maxCandidates
    );

    List<StationReadCandidate> findByIds(
            List<UUID> stationIds,
            VehicleProfileCode vehicleProfile
    );
}

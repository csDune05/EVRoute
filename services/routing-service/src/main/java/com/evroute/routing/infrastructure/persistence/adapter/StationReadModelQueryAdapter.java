package com.evroute.routing.infrastructure.persistence.adapter;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.infrastructure.persistence.query.StationReadModelCandidateQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StationReadModelQueryAdapter implements StationReadModelQueryPort {

    private final StationReadModelCandidateQuery candidateQuery;

    @Override
    public List<StationReadCandidate> findCandidatesWithinRadius(
            GeoPoint origin,
            VehicleProfileCode vehicleProfile,
            int searchRadiusMeters,
            StationCandidateFilter filter,
            int maxCandidates
    ) {
        return candidateQuery.findCandidatesWithinRadius(
                origin,
                vehicleProfile,
                searchRadiusMeters,
                filter,
                maxCandidates
        );
    }

    @Override
    public List<StationReadCandidate> findCandidatesAlongCorridor(
            GeoLineString corridorLine,
            VehicleProfileCode vehicleProfile,
            int corridorBufferMeters,
            StationCandidateFilter filter,
            int maxCandidates
    ) {
        return candidateQuery.findCandidatesAlongCorridor(
                corridorLine,
                vehicleProfile,
                corridorBufferMeters,
                filter,
                maxCandidates
        );
    }

    @Override
    public List<StationReadCandidate> findByIds(
            List<UUID> stationIds,
            VehicleProfileCode vehicleProfile
    ) {
        return candidateQuery.findByIds(stationIds, vehicleProfile);
    }
}

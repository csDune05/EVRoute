package com.evroute.charging.domain.port.out;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;

import java.time.Instant;

public interface StationSearchPort {

    PageResult<StationSummary> searchStations(
            StationFilterCriteria criteria,
            StationSort sort,
            int page,
            int size,
            Instant evaluationTime
    );

    StationMapPinResult findMapPins(
            StationFilterCriteria criteria,
            int limit,
            Instant evaluationTime
    );

    PageResult<NearbyStationSummary> findNearbyStations(
            GeoPoint origin,
            int radiusMeters,
            StationFilterCriteria criteria,
            int page,
            int size,
            Instant evaluationTime
    );
}

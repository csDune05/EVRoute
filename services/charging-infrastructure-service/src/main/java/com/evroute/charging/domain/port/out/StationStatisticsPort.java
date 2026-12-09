package com.evroute.charging.domain.port.out;

import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;

import java.time.Instant;

public interface StationStatisticsPort {

    StationStatistics getStationStatistics(
            StationStatisticDimension groupBy,
            StationFilterCriteria criteria,
            Instant generatedAt
    );

    StationDensityGrid getStationDensity(
            BoundingBox boundingBox,
            int cellSizeMeters,
            StationFilterCriteria criteria,
            Instant generatedAt
    );
}

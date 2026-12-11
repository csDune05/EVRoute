package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatisticBucket;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.port.out.StationStatisticsPort;
import com.evroute.charging.infrastructure.persistence.query.StationStatisticsQuery;
import com.evroute.charging.infrastructure.persistence.query.StationStatisticsQuery.TotalsRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class StationStatisticsPersistenceAdapter implements StationStatisticsPort {

    private final StationStatisticsQuery stationStatisticsQuery;

    @Override
    public StationStatistics getStationStatistics(
            StationStatisticDimension groupBy,
            StationFilterCriteria criteria,
            Instant generatedAt
    ) {
        TotalsRow totals = stationStatisticsQuery.getStationTotals(criteria, generatedAt);
        if (totals.stationCount() == 0) {
            return new StationStatistics(groupBy, 0L, 0L, List.of(), generatedAt);
        }

        List<StationStatisticBucket> buckets = stationStatisticsQuery.getStationBuckets(
                groupBy, criteria, generatedAt
        );

        return new StationStatistics(
                groupBy,
                totals.stationCount(),
                totals.serviceCount(),
                buckets,
                generatedAt
        );
    }

    @Override
    public StationDensityGrid getStationDensity(
            BoundingBox boundingBox,
            int cellSizeMeters,
            StationFilterCriteria criteria,
            Instant generatedAt
    ) {
        List<StationDensityCell> cells = stationStatisticsQuery.getStationDensityCells(
                boundingBox, cellSizeMeters, criteria, generatedAt
        );
        long maxCount = cells.stream()
                .mapToLong(StationDensityCell::stationCount)
                .max()
                .orElse(0L);

        return new StationDensityGrid(boundingBox, cellSizeMeters, maxCount, cells, generatedAt);
    }
}

package com.evroute.charging.presentation.rest.mapper;

import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatisticBucket;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.presentation.rest.dto.response.GeoPointResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDensityCellResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDensityResponse;
import com.evroute.charging.presentation.rest.dto.response.StationStatisticBucketResponse;
import com.evroute.charging.presentation.rest.dto.response.StationStatisticsResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StatisticsRestMapper {

    public StationStatisticsResponse toStatisticsResponse(StationStatistics statistics) {
        List<StationStatisticBucketResponse> buckets = statistics.buckets().stream()
                .map(StatisticsRestMapper::toBucketResponse)
                .toList();

        return new StationStatisticsResponse(
                statistics.groupBy(),
                statistics.stationCount(),
                statistics.serviceCount(),
                buckets,
                statistics.generatedAt()
        );
    }

    public StationDensityResponse toDensityResponse(StationDensityGrid grid) {
        List<StationDensityCellResponse> cells = grid.cells().stream()
                .map(StatisticsRestMapper::toCellResponse)
                .toList();

        return new StationDensityResponse(
                grid.boundingBox().format(),
                grid.cellSizeMeters(),
                grid.maximumStationCount(),
                cells,
                grid.generatedAt()
        );
    }

    private static StationStatisticBucketResponse toBucketResponse(StationStatisticBucket bucket) {
        return new StationStatisticBucketResponse(
                bucket.key(),
                bucket.label(),
                bucket.stationCount(),
                bucket.serviceCount()
        );
    }

    private static StationDensityCellResponse toCellResponse(StationDensityCell cell) {
        return new StationDensityCellResponse(
                cell.cellId(),
                GeoPointResponse.from(cell.center()),
                cell.stationCount()
        );
    }
}

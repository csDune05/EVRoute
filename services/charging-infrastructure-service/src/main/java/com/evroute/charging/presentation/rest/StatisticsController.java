package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.application.usecase.GetStationDensityUseCase;
import com.evroute.charging.application.usecase.GetStationStatisticsUseCase;
import com.evroute.charging.presentation.rest.dto.StationDensityResponse;
import com.evroute.charging.presentation.rest.dto.StationStatisticsResponse;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser.RawStationFilterParams;
import com.evroute.charging.presentation.rest.mapper.StatisticsRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final GetStationStatisticsUseCase getStationStatisticsUseCase;
    private final GetStationDensityUseCase getStationDensityUseCase;
    private final StationFilterParamParser filterParamParser;
    private final StatisticsRestMapper statisticsRestMapper;

    @GetMapping("/stations")
    public StationStatisticsResponse getStationStatistics(
            @RequestParam(required = false) String groupBy,
            @RequestParam(required = false) String bbox,
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @RequestParam(required = false) List<String> operatorIds,
            @RequestParam(required = false) List<String> serviceTypes,
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @RequestParam(required = false) List<String> currentTypes,
            @RequestParam(required = false) String minPowerKw,
            @RequestParam(required = false) String maxPowerKw,
            @RequestParam(required = false) List<String> statuses
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, null, null, null, null, null, statuses
        );
        GetStationStatisticsQuery query = filterParamParser.parseStatisticsQuery(groupBy, raw);
        return statisticsRestMapper.toStatisticsResponse(getStationStatisticsUseCase.execute(query));
    }

    @GetMapping("/station-density")
    public StationDensityResponse getStationDensity(
            @RequestParam(required = false) String bbox,
            @RequestParam(required = false) String cellSizeMeters,
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @RequestParam(required = false) List<String> operatorIds,
            @RequestParam(required = false) List<String> serviceTypes,
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @RequestParam(required = false) List<String> currentTypes,
            @RequestParam(required = false) String minPowerKw,
            @RequestParam(required = false) String maxPowerKw,
            @RequestParam(required = false) List<String> statuses
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, null, null, null, null, null, statuses
        );
        GetStationDensityQuery query = filterParamParser.parseDensityQuery(cellSizeMeters, raw);
        return statisticsRestMapper.toDensityResponse(getStationDensityUseCase.execute(query));
    }
}

package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.application.usecase.GetStationDensityUseCase;
import com.evroute.charging.application.usecase.GetStationStatisticsUseCase;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatisticBucket;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StatisticsRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StatisticsController.class)
@Import({
        StationFilterParamParser.class,
        StatisticsRestMapper.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class StatisticsControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetStationStatisticsUseCase getStationStatisticsUseCase;

    @MockitoBean
    private GetStationDensityUseCase getStationDensityUseCase;

    @Test
    void getStationStatistics_shouldReturnOpenApiCompliantResponse() throws Exception {
        StationStatistics stats = new StationStatistics(
                StationStatisticDimension.OPERATOR,
                1460L,
                1653L,
                List.of(new StationStatisticBucket("op-1", "VinFast", 900L, 950L)),
                NOW
        );
        when(getStationStatisticsUseCase.execute(any(GetStationStatisticsQuery.class))).thenReturn(stats);

        mockMvc.perform(get("/api/v1/statistics/stations")
                        .param("groupBy", "OPERATOR")
                        .param("serviceTypes", "CAR_CHARGING"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.groupBy").value("OPERATOR"))
                .andExpect(jsonPath("$.stationCount").value(1460))
                .andExpect(jsonPath("$.serviceCount").value(1653))
                .andExpect(jsonPath("$.buckets[0].key").value("op-1"))
                .andExpect(jsonPath("$.buckets[0].label").value("VinFast"))
                .andExpect(jsonPath("$.buckets[0].stationCount").value(900))
                .andExpect(jsonPath("$.buckets[0].serviceCount").value(950))
                .andExpect(jsonPath("$.generatedAt").value(NOW.toString()));
    }

    @Test
    void getStationStatistics_shouldReturn400_whenGroupByMissingOrInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/statistics/stations"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("groupBy"));

        mockMvc.perform(get("/api/v1/statistics/stations").param("groupBy", "UNKNOWN_DIM"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("groupBy"));
    }

    @Test
    void getStationDensity_shouldReturnHeatmapCellsMatchingOpenApiSchema() throws Exception {
        BoundingBox bbox = new BoundingBox(105.70, 20.90, 106.00, 21.20);
        StationDensityGrid grid = new StationDensityGrid(
                bbox,
                1000,
                18L,
                List.of(new StationDensityCell("1000:11777:2393", new GeoPoint(21.0285, 105.8542), 18L)),
                NOW
        );
        when(getStationDensityUseCase.execute(any(GetStationDensityQuery.class))).thenReturn(grid);

        mockMvc.perform(get("/api/v1/statistics/station-density")
                        .param("bbox", "105.70,20.90,106.00,21.20")
                        .param("cellSizeMeters", "1000"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.bbox").value("105.7,20.9,106.0,21.2"))
                .andExpect(jsonPath("$.cellSizeMeters").value(1000))
                .andExpect(jsonPath("$.maximumStationCount").value(18))
                .andExpect(jsonPath("$.cells[0].cellId").value("1000:11777:2393"))
                .andExpect(jsonPath("$.cells[0].center.latitude").value(21.0285))
                .andExpect(jsonPath("$.cells[0].center.longitude").value(105.8542))
                .andExpect(jsonPath("$.cells[0].stationCount").value(18))
                .andExpect(jsonPath("$.generatedAt").value(NOW.toString()));
    }

    @Test
    void getStationDensity_shouldReturn400AggregatingMissingBboxAndInvalidCellSize() throws Exception {
        mockMvc.perform(get("/api/v1/statistics/station-density").param("cellSizeMeters", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("bbox", "cellSizeMeters")));
    }
}

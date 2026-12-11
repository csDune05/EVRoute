package com.evroute.charging.infrastructure.persistence;

import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationMapPin;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.domain.port.out.DatabaseHealthPort;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationSearchPort;
import com.evroute.charging.domain.port.out.StationStatisticsPort;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "evroute.charging.outbox.relay-enabled=false",
        "spring.kafka.admin.auto-create=false"
})
class StationSpatialQueryIntegrationTest {

    // Tuesday 2026-12-08 10:00:00+07:00
    private static final Instant EVAL_TIME = Instant.parse("2026-12-08T03:00:00Z");
    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);
    private static final GeoPoint HO_CHI_MINH = new GeoPoint(10.7769, 106.7009);
    private static final BoundingBox HANOI_CORE_BBOX = new BoundingBox(105.75, 20.95, 105.95, 21.10);
    private static final BoundingBox HCMC_BBOX = new BoundingBox(106.60, 10.70, 106.80, 10.85);

    @Autowired
    private DatabaseHealthPort databaseHealthPort;

    @Autowired
    private ReferenceDataQueryPort referenceDataQueryPort;

    @Autowired
    private StationSearchPort stationSearchPort;

    @Autowired
    private StationDetailPort stationDetailPort;

    @Autowired
    private StationStatisticsPort stationStatisticsPort;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void swaggerUiAndOpenApiDocs_shouldExposeAllPublicEndpointsAndRespectGatewayPrefix() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs/swagger-config")
                        .header("X-Forwarded-Host", "localhost:8080")
                        .header("X-Forwarded-Proto", "http")
                        .header("X-Forwarded-Prefix", "/charging-infrastructure"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/charging-infrastructure/v3/api-docs"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("EVRoute Charging Infrastructure API"))
                .andExpect(jsonPath("$.servers[0].url").value("/charging-infrastructure"))
                .andExpect(jsonPath("$.servers[1].url").value("/"))
                .andExpect(jsonPath("$.paths['/api/v1/health']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/stations']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/stations/map-pins']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/stations/nearby']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/stations/{stationId}']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/stations/{stationId}/availability']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/operators']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/connector-types']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/administrative-areas']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/statistics/stations']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/statistics/station-density']").exists());
    }

    @Test
    void healthAndReferenceData_shouldReadRealHanoiCatalog() {
        assertThat(databaseHealthPort.isDatabaseReachable()).isTrue();

        List<Operator> operators = referenceDataQueryPort.findOperators(null);
        List<Operator> vinOperators = referenceDataQueryPort.findOperators("vin");
        List<ConnectorType> connectors = referenceDataQueryPort.findConnectorTypes();
        List<AdministrativeArea> areas = referenceDataQueryPort.findAdministrativeAreas("Hà Nội", true);

        assertThat(operators).isNotEmpty();
        assertThat(vinOperators).isNotEmpty();
        assertThat(connectors).isNotEmpty();
        assertThat(areas).isNotEmpty();
    }

    @Test
    void searchStations_shouldSupportVietnameseSearchBboxPowerFilterAndNullsLastSort() {
        PageResult<StationSummary> asciiSearch = stationSearchPort.searchStations(
                StationFilterCriteria.builder().searchQuery("long bien").build(),
                StationSort.DEFAULT,
                0,
                10,
                EVAL_TIME
        );
        PageResult<StationSummary> accentedSearch = stationSearchPort.searchStations(
                StationFilterCriteria.builder().searchQuery("Long Biên").build(),
                StationSort.DEFAULT,
                0,
                10,
                EVAL_TIME
        );

        assertThat(asciiSearch.page().totalElements()).isPositive();
        assertThat(asciiSearch.page().totalElements()).isEqualTo(accentedSearch.page().totalElements());

        PageResult<StationSummary> bboxAndPower = stationSearchPort.searchStations(
                StationFilterCriteria.builder()
                        .boundingBox(HANOI_CORE_BBOX)
                        .serviceTypes(Set.of(StationServiceType.CAR_CHARGING))
                        .minPowerKw(new BigDecimal("60"))
                        .build(),
                StationSort.parse("maxPowerKw,desc"),
                0,
                20,
                EVAL_TIME
        );

        assertThat(bboxAndPower.items()).isNotEmpty();

        BigDecimal previousPower = null;
        for (StationSummary item : bboxAndPower.items()) {
            assertThat(item.location()).isNotNull();
            assertThat(item.location().longitude()).isBetween(
                    HANOI_CORE_BBOX.minLongitude(), HANOI_CORE_BBOX.maxLongitude()
            );
            assertThat(item.location().latitude()).isBetween(
                    HANOI_CORE_BBOX.minLatitude(), HANOI_CORE_BBOX.maxLatitude()
            );
            assertThat(item.maximumPowerKw()).isNotNull();
            assertThat(item.maximumPowerKw()).isGreaterThanOrEqualTo(new BigDecimal("60"));
            if (previousPower != null) {
                assertThat(item.maximumPowerKw()).isLessThanOrEqualTo(previousPower);
            }
            previousPower = item.maximumPowerKw();
        }

        PageResult<StationSummary> openStrict = stationSearchPort.searchStations(
                StationFilterCriteria.builder().openNow(true).includeUnknownOpeningHours(false).build(),
                StationSort.DEFAULT,
                0,
                5,
                EVAL_TIME
        );
        PageResult<StationSummary> openWithUnknown = stationSearchPort.searchStations(
                StationFilterCriteria.builder().openNow(true).includeUnknownOpeningHours(true).build(),
                StationSort.DEFAULT,
                0,
                5,
                EVAL_TIME
        );

        assertThat(openWithUnknown.page().totalElements())
                .isGreaterThanOrEqualTo(openStrict.page().totalElements());
    }

    @Test
    void findStationDetailAndAvailability_shouldLoadRealStationWithoutJdbcErrors() {
        PageResult<StationSummary> page = stationSearchPort.searchStations(
                StationFilterCriteria.builder().build(),
                StationSort.DEFAULT,
                0,
                1,
                EVAL_TIME
        );
        assertThat(page.items()).isNotEmpty();

        UUID realStationId = page.items().getFirst().id();
        Optional<StationDetail> detailOpt = stationDetailPort.findStationDetailById(realStationId, EVAL_TIME);
        Optional<StationAvailability> availOpt =
                stationDetailPort.findStationAvailabilityById(realStationId, EVAL_TIME);

        assertThat(detailOpt).isPresent();
        assertThat(detailOpt.get().summary().id()).isEqualTo(realStationId);
        assertThat(detailOpt.get().services()).isNotEmpty();

        assertThat(availOpt).isPresent();
        assertThat(availOpt.get().stationId()).isEqualTo(realStationId);
        assertThat(availOpt.get().generatedAt()).isEqualTo(EVAL_TIME);

        UUID missingId = UUID.fromString("00000000-0000-0000-0000-000000000000");
        assertThat(stationDetailPort.findStationDetailById(missingId, EVAL_TIME)).isEmpty();
        assertThat(stationDetailPort.findStationAvailabilityById(missingId, EVAL_TIME)).isEmpty();
    }

    @Test
    void findMapPins_shouldRespectLimitAndTruncationFlag() {
        StationFilterCriteria defaultCriteria = StationFilterCriteria.builder().build();

        StationMapPinResult fullResult = stationSearchPort.findMapPins(defaultCriteria, 2000, EVAL_TIME);
        StationMapPinResult limitedResult = stationSearchPort.findMapPins(defaultCriteria, 10, EVAL_TIME);

        assertThat(fullResult.totalElements()).isPositive();
        assertThat(fullResult.items()).isNotEmpty();
        for (StationMapPin pin : limitedResult.items()) {
            assertThat(pin.location()).isNotNull();
            assertThat(pin.openingStatus()).isNotNull();
        }
        assertThat(limitedResult.items()).hasSize(10);
        assertThat(limitedResult.truncated()).isTrue();
    }

    @Test
    void findNearbyStations_shouldUsePostGisLonLatOrderAndSortByAscendingDistance() {
        StationFilterCriteria defaultCriteria = StationFilterCriteria.builder().build();

        PageResult<NearbyStationSummary> nearHoanKiem = stationSearchPort.findNearbyStations(
                HOAN_KIEM, 3000, defaultCriteria, 0, 20, EVAL_TIME
        );
        PageResult<NearbyStationSummary> nearHcmc = stationSearchPort.findNearbyStations(
                HO_CHI_MINH, 5000, defaultCriteria, 0, 20, EVAL_TIME
        );

        assertThat(nearHoanKiem.items()).isNotEmpty();

        double previousDistance = -1.0;
        for (NearbyStationSummary item : nearHoanKiem.items()) {
            assertThat(item.distanceMeters()).isBetween(0.0, 3000.0);
            assertThat(item.distanceMeters()).isGreaterThanOrEqualTo(previousDistance);
            previousDistance = item.distanceMeters();
        }

        assertThat(nearHcmc.items()).isEmpty();
        assertThat(nearHcmc.page().totalElements()).isZero();
    }

    @Test
    void statisticsAndDensity_shouldAggregateAllFourDimensionsAndPostGisGrid() {
        StationFilterCriteria defaultCriteria = StationFilterCriteria.builder().build();

        for (StationStatisticDimension dimension : StationStatisticDimension.values()) {
            StationStatistics stats = stationStatisticsPort.getStationStatistics(
                    dimension, defaultCriteria, EVAL_TIME
            );
            assertThat(stats.groupBy()).isEqualTo(dimension);
            assertThat(stats.stationCount()).isPositive();
            assertThat(stats.serviceCount()).isPositive();
            assertThat(stats.buckets()).isNotEmpty();
        }

        StationDensityGrid hanoiGrid = stationStatisticsPort.getStationDensity(
                HANOI_CORE_BBOX, 1000, defaultCriteria, EVAL_TIME
        );

        assertThat(hanoiGrid.cells()).isNotEmpty();
        assertThat(hanoiGrid.maximumStationCount()).isEqualTo(hanoiGrid.cells().getFirst().stationCount());
        for (StationDensityCell cell : hanoiGrid.cells()) {
            assertThat(cell.cellId()).startsWith("1000:");
            assertThat(cell.stationCount()).isPositive();
            assertThat(cell.center().latitude()).isBetween(20.8, 21.3);
            assertThat(cell.center().longitude()).isBetween(105.6, 106.1);
        }

        StationDensityGrid emptyGrid = stationStatisticsPort.getStationDensity(
                HCMC_BBOX, 1000, defaultCriteria, EVAL_TIME
        );

        assertThat(emptyGrid.maximumStationCount()).isZero();
        assertThat(emptyGrid.cells()).isEmpty();
    }
}

package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.infrastructure.persistence.adapter.StationStatisticsPersistenceAdapter;
import com.evroute.charging.infrastructure.persistence.query.StationStatisticsQuery.TotalsRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StationStatisticsQueryTest {

    private static final Instant EVAL_TIME = Instant.parse("2026-12-08T03:00:00Z");

    @Mock
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Mock
    private StationStatisticsQuery mockedStatisticsQuery;

    @Test
    void buildBucketsSql_shouldSupportAllFourDimensionsWithServiceAndCapabilityScope() {
        StationStatisticsQuery query = new StationStatisticsQuery(jdbcTemplate, new StationFilterSqlBuilder());
        StationFilterCriteria criteria = StationFilterCriteria.builder()
                .serviceTypes(Set.of(StationServiceType.CAR_CHARGING))
                .connectorTypeCodes(List.of("CCS2"))
                .build();

        assertThat(query.buildBucketsSql(StationStatisticDimension.ADMINISTRATIVE_AREA, "WHERE 1=1", criteria))
                .contains("LEFT JOIN administrative_areas aa")
                .contains("ss.service_type::text IN (:serviceTypes)");
        assertThat(query.buildBucketsSql(StationStatisticDimension.OPERATOR, "WHERE 1=1", criteria))
                .contains("JOIN operators op ON op.id = ss.operator_id");
        assertThat(query.buildBucketsSql(StationStatisticDimension.SERVICE_TYPE, "WHERE 1=1", criteria))
                .contains("GROUP BY ss.service_type::text");
        assertThat(query.buildBucketsSql(StationStatisticDimension.CONNECTOR_TYPE, "WHERE 1=1", criteria))
                .contains("JOIN connector_types ct ON ct.id = cc.connector_type_id")
                .contains("UPPER(ct.code) IN (:connectorTypeCodes)");
    }

    @Test
    void buildDensitySql_shouldProjectToWebMercatorAndTransformCellCenterBackToWgs84() {
        String sql = StationStatisticsQuery.buildDensitySql("WHERE 1=1 AND s.geom IS NOT NULL");

        assertThat(sql)
                .contains("ST_Transform(s.geom, 3857)")
                .contains(":cellSizeMeters")
                .contains("ST_SetSRID")
                .contains("3857")
                .contains("4326")
                .contains("ORDER BY station_count DESC, cell_id ASC");
    }

    @Test
    void adapter_shouldShortCircuitBucketsWhenStationCountIsZeroAndComputeMaxDensity() {
        StationStatisticsPersistenceAdapter adapter =
                new StationStatisticsPersistenceAdapter(mockedStatisticsQuery);
        StationFilterCriteria criteria = StationFilterCriteria.builder().build();
        when(mockedStatisticsQuery.getStationTotals(criteria, EVAL_TIME)).thenReturn(new TotalsRow(0L, 0L));

        StationStatistics emptyStats = adapter.getStationStatistics(
                StationStatisticDimension.OPERATOR, criteria, EVAL_TIME
        );

        assertThat(emptyStats.stationCount()).isZero();
        assertThat(emptyStats.buckets()).isEmpty();
        verify(mockedStatisticsQuery).getStationTotals(criteria, EVAL_TIME);
        verifyNoMoreInteractions(mockedStatisticsQuery);

        BoundingBox bbox = new BoundingBox(105.70, 20.90, 106.00, 21.20);
        List<StationDensityCell> cells = List.of(
                new StationDensityCell("1000:11777:2393", new GeoPoint(21.0285, 105.8542), 18L),
                new StationDensityCell("1000:11778:2393", new GeoPoint(21.0285, 105.8632), 7L)
        );
        when(mockedStatisticsQuery.getStationDensityCells(bbox, 1000, criteria, EVAL_TIME)).thenReturn(cells);

        StationDensityGrid grid = adapter.getStationDensity(bbox, 1000, criteria, EVAL_TIME);

        assertThat(grid.maximumStationCount()).isEqualTo(18L);
        assertThat(grid.cells()).hasSize(2);
    }
}

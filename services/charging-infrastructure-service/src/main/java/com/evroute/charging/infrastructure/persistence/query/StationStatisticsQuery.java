package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityCell;
import com.evroute.charging.domain.model.projection.statistics.StationStatisticBucket;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.infrastructure.persistence.query.StationFilterSqlBuilder.SqlFilterFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class StationStatisticsQuery {

    private static final String UNASSIGNED_AREA_KEY = "UNASSIGNED";
    private static final String UNASSIGNED_AREA_LABEL = "Chưa phân khu vực";

    private static final RowMapper<TotalsRow> TOTALS_ROW_MAPPER = (rs, rowNum) ->
            new TotalsRow(rs.getLong("station_count"), rs.getLong("service_count"));

    private static final RowMapper<StationStatisticBucket> BUCKET_ROW_MAPPER = (rs, rowNum) ->
            new StationStatisticBucket(
                    rs.getString("bucket_key"),
                    rs.getString("bucket_label"),
                    rs.getLong("station_count"),
                    rs.getLong("service_count")
            );

    private static final RowMapper<StationDensityCell> DENSITY_CELL_MAPPER = (rs, rowNum) ->
            new StationDensityCell(
                    rs.getString("cell_id"),
                    new GeoPoint(rs.getDouble("center_lat"), rs.getDouble("center_lon")),
                    rs.getLong("station_count")
            );

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final StationFilterSqlBuilder filterSqlBuilder;

    public TotalsRow getStationTotals(StationFilterCriteria criteria, Instant evaluationTime) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, false);
        String serviceScope = filterSqlBuilder.buildServiceScopeClause(criteria);
        String sql = """
                WITH filtered_stations AS (
                    SELECT s.id
                    FROM stations s
                    %s
                )
                SELECT
                    COUNT(DISTINCT fs.id) AS station_count,
                    COUNT(DISTINCT ss.id) AS service_count
                FROM filtered_stations fs
                LEFT JOIN station_services ss
                    ON ss.station_id = fs.id
                    %s
                """.formatted(filter.whereClause(), serviceScope);

        TotalsRow row = jdbcTemplate.queryForObject(sql, filter.params(), TOTALS_ROW_MAPPER);

        return row != null ? row : new TotalsRow(0L, 0L);
    }

    public List<StationStatisticBucket> getStationBuckets(
            StationStatisticDimension groupBy,
            StationFilterCriteria criteria,
            Instant evaluationTime
    ) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, false);
        String sql = buildBucketsSql(groupBy, filter.whereClause(), criteria);

        return jdbcTemplate.query(sql, filter.params(), BUCKET_ROW_MAPPER);
    }

    public List<StationDensityCell> getStationDensityCells(
            BoundingBox boundingBox,
            int cellSizeMeters,
            StationFilterCriteria criteria,
            Instant evaluationTime
    ) {
        StationFilterCriteria scopedCriteria = ensureBoundingBox(criteria, boundingBox);
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(scopedCriteria, evaluationTime, true);
        MapSqlParameterSource params = copyParams(filter.params());
        params.addValue("cellSizeMeters", cellSizeMeters);

        String sql = buildDensitySql(filter.whereClause());

        return jdbcTemplate.query(sql, params, DENSITY_CELL_MAPPER);
    }

    String buildBucketsSql(
            StationStatisticDimension groupBy,
            String whereClause,
            StationFilterCriteria criteria
    ) {
        String serviceScope = filterSqlBuilder.buildServiceScopeClause(criteria);
        String capabilityScope = filterSqlBuilder.buildCapabilityScopeClause(criteria);

        return switch (groupBy) {
            case ADMINISTRATIVE_AREA -> """
                    WITH filtered_stations AS (
                        SELECT s.id, s.administrative_area_id
                        FROM stations s
                        %s
                    )
                    SELECT
                        COALESCE(aa.id::text, '%s') AS bucket_key,
                        COALESCE(aa.name, '%s') AS bucket_label,
                        COUNT(DISTINCT fs.id) AS station_count,
                        COUNT(DISTINCT ss.id) AS service_count
                    FROM filtered_stations fs
                    LEFT JOIN administrative_areas aa ON aa.id = fs.administrative_area_id
                    LEFT JOIN station_services ss ON ss.station_id = fs.id %s
                    GROUP BY COALESCE(aa.id::text, '%s'), COALESCE(aa.name, '%s')
                    ORDER BY station_count DESC, bucket_label ASC, bucket_key ASC
                    """.formatted(
                    whereClause,
                    UNASSIGNED_AREA_KEY,
                    UNASSIGNED_AREA_LABEL,
                    serviceScope,
                    UNASSIGNED_AREA_KEY,
                    UNASSIGNED_AREA_LABEL
            );

            case OPERATOR -> """
                    WITH filtered_stations AS (
                        SELECT s.id
                        FROM stations s
                        %s
                    )
                    SELECT
                        op.id::text AS bucket_key,
                        op.name AS bucket_label,
                        COUNT(DISTINCT fs.id) AS station_count,
                        COUNT(DISTINCT ss.id) AS service_count
                    FROM filtered_stations fs
                    JOIN station_services ss ON ss.station_id = fs.id %s
                    JOIN operators op ON op.id = ss.operator_id
                    GROUP BY op.id, op.name
                    ORDER BY station_count DESC, bucket_label ASC, bucket_key ASC
                    """.formatted(whereClause, serviceScope);

            case SERVICE_TYPE -> """
                    WITH filtered_stations AS (
                        SELECT s.id
                        FROM stations s
                        %s
                    )
                    SELECT
                        ss.service_type::text AS bucket_key,
                        CASE ss.service_type::text
                            WHEN 'CAR_CHARGING' THEN 'Sạc ô tô'
                            WHEN 'MOTORBIKE_CHARGING' THEN 'Sạc xe máy điện'
                            WHEN 'BATTERY_SWAP' THEN 'Đổi pin'
                            ELSE ss.service_type::text
                        END AS bucket_label,
                        COUNT(DISTINCT fs.id) AS station_count,
                        COUNT(DISTINCT ss.id) AS service_count
                    FROM filtered_stations fs
                    JOIN station_services ss ON ss.station_id = fs.id %s
                    GROUP BY ss.service_type::text
                    ORDER BY station_count DESC, bucket_label ASC, bucket_key ASC
                    """.formatted(whereClause, serviceScope);

            case CONNECTOR_TYPE -> """
                    WITH filtered_stations AS (
                        SELECT s.id
                        FROM stations s
                        %s
                    )
                    SELECT
                        ct.code AS bucket_key,
                        ct.display_name AS bucket_label,
                        COUNT(DISTINCT fs.id) AS station_count,
                        COUNT(DISTINCT ss.id) AS service_count
                    FROM filtered_stations fs
                    JOIN station_services ss ON ss.station_id = fs.id %s
                    JOIN charging_capabilities cc ON cc.station_service_id = ss.id
                    JOIN connector_types ct ON ct.id = cc.connector_type_id
                    WHERE 1=1 %s
                    GROUP BY ct.code, ct.display_name
                    ORDER BY station_count DESC, bucket_label ASC, bucket_key ASC
                    """.formatted(whereClause, serviceScope, capabilityScope);
        };
    }

    static String buildDensitySql(String whereClause) {
        return """
                WITH snapped AS (
                    SELECT
                        FLOOR(ST_X(ST_Transform(s.geom, %d)) / :cellSizeMeters)::bigint AS cell_x,
                        FLOOR(ST_Y(ST_Transform(s.geom, %d)) / :cellSizeMeters)::bigint AS cell_y
                    FROM stations s
                    %s
                ),
                grouped AS (
                    SELECT
                        cell_x,
                        cell_y,
                        COUNT(*) AS station_count,
                        ST_Transform(
                            ST_SetSRID(
                                ST_MakePoint(
                                    (cell_x + 0.5) * :cellSizeMeters,
                                    (cell_y + 0.5) * :cellSizeMeters
                                ),
                                %d
                            ),
                            %d
                        ) AS center_geom
                    FROM snapped
                    GROUP BY cell_x, cell_y
                )
                SELECT
                    :cellSizeMeters || ':' || cell_x || ':' || cell_y AS cell_id,
                    ST_Y(center_geom) AS center_lat,
                    ST_X(center_geom) AS center_lon,
                    station_count
                FROM grouped
                ORDER BY station_count DESC, cell_id ASC
                """.formatted(
                GeoConstants.SRID_WEB_MERCATOR,
                GeoConstants.SRID_WEB_MERCATOR,
                whereClause,
                GeoConstants.SRID_WEB_MERCATOR,
                GeoConstants.SRID_WGS84
        );
    }

    private static StationFilterCriteria ensureBoundingBox(
            StationFilterCriteria criteria,
            BoundingBox boundingBox
    ) {
        if (boundingBox.equals(criteria.boundingBox())) {
            return criteria;
        }

        return StationFilterCriteria.builder()
                .searchQuery(criteria.searchQuery())
                .boundingBox(boundingBox)
                .administrativeAreaIds(criteria.administrativeAreaIds())
                .operatorIds(criteria.operatorIds())
                .serviceTypes(criteria.serviceTypes())
                .connectorTypeCodes(criteria.connectorTypeCodes())
                .currentTypes(criteria.currentTypes())
                .minPowerKw(criteria.minPowerKw())
                .maxPowerKw(criteria.maxPowerKw())
                .servicePriceType(criteria.servicePriceType())
                .maxPriceAmount(criteria.maxPriceAmount())
                .hasPrice(criteria.hasPrice())
                .openNow(criteria.openNow())
                .includeUnknownOpeningHours(criteria.includeUnknownOpeningHours())
                .statuses(criteria.statuses())
                .build();
    }

    private static MapSqlParameterSource copyParams(MapSqlParameterSource source) {
        MapSqlParameterSource copy = new MapSqlParameterSource();
        copy.addValues(source.getValues());
        return copy;
    }

    public record TotalsRow(long stationCount, long serviceCount) {
    }
}

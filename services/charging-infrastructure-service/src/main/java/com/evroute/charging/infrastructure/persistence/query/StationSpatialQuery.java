package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.SortDirection;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationSortField;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.infrastructure.persistence.query.StationFilterSqlBuilder.SqlFilterFragment;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.SQLException;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StationSpatialQuery {

    private static final String BASE_SELECT_COLUMNS = """
            s.id,
            s.name,
            s.address_text,
            s.latitude,
            s.longitude,
            aa.id AS area_id,
            aa.code AS area_code,
            aa.name AS area_name,
            aa.city_name AS area_city_name,
            aa.area_type AS area_type,
            s.timezone,
            s.status::text AS status,
            s.bookable,
            s.phone_number,
            s.image_url,
            s.last_verified_at,
            s.created_at,
            s.updated_at
            """;

    private static final String MAX_POWER_LATERAL_JOIN = """
            LEFT JOIN LATERAL (
                SELECT MAX(cc.max_power_kw) AS max_power_kw
                FROM station_services ss_mp
                JOIN charging_capabilities cc ON cc.station_service_id = ss_mp.id
                WHERE ss_mp.station_id = s.id
            ) mp ON TRUE
            """;

    private static final String NEARBY_PREDICATE = """
             AND ST_DWithin(
                s.geom::geography,
                ST_SetSRID(ST_MakePoint(:originLon, :originLat), %d)::geography,
                :radiusMeters
            )
            """.formatted(GeoConstants.SRID_WGS84);

    private static final String DISTANCE_EXPRESSION = """
            ROUND(
                ST_Distance(
                    s.geom::geography,
                    ST_SetSRID(ST_MakePoint(:originLon, :originLat), %d)::geography
                )::numeric,
                1
            )::double precision AS distance_meters
            """.formatted(GeoConstants.SRID_WGS84);

    private static final RowMapper<StationCoreRow> STATION_CORE_MAPPER =
            (rs, rowNum) -> StationQueryRows.mapStationCoreRow(rs, false);

    private static final RowMapper<StationCoreRow> NEARBY_CORE_MAPPER =
            (rs, rowNum) -> StationQueryRows.mapStationCoreRow(rs, true);

    private static final RowMapper<StationMapPinRow> MAP_PIN_ROW_MAPPER = (rs, rowNum) ->
            new StationMapPinRow(
                    StationQueryRows.readUuid(rs, "id"),
                    rs.getString("name"),
                    rs.getBigDecimal("latitude"),
                    rs.getBigDecimal("longitude"),
                    rs.getString("timezone"),
                    StationStatus.valueOf(rs.getString("status")),
                    rs.getBoolean("bookable"),
                    readServiceTypes(rs.getArray("service_types")),
                    rs.getBigDecimal("max_power_kw")
            );

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final StationFilterSqlBuilder filterSqlBuilder;

    public long countStations(StationFilterCriteria criteria, Instant evaluationTime) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, false);
        String sql = "SELECT COUNT(*) FROM stations s " + filter.whereClause();
        Long count = jdbcTemplate.queryForObject(sql, filter.params(), Long.class);

        return count != null ? count : 0L;
    }

    public List<StationCoreRow> findStationsPage(
            StationFilterCriteria criteria,
            StationSort sort,
            int page,
            int size,
            Instant evaluationTime
    ) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, false);
        MapSqlParameterSource params = copyParams(filter.params());
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);

        String powerJoin = sort.field() == StationSortField.MAX_POWER_KW ? MAX_POWER_LATERAL_JOIN : "";
        String orderBy = resolveOrderByClause(sort);

        String sql = "SELECT " + BASE_SELECT_COLUMNS
                + " FROM stations s"
                + " LEFT JOIN administrative_areas aa ON aa.id = s.administrative_area_id "
                + powerJoin
                + " " + filter.whereClause()
                + " " + orderBy
                + " LIMIT :limit OFFSET :offset";

        return jdbcTemplate.query(sql, params, STATION_CORE_MAPPER);
    }

    public long countMapPins(StationFilterCriteria criteria, Instant evaluationTime) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, true);
        String sql = "SELECT COUNT(*) FROM stations s " + filter.whereClause();
        Long count = jdbcTemplate.queryForObject(sql, filter.params(), Long.class);

        return count != null ? count : 0L;
    }

    public List<StationMapPinRow> findMapPins(
            StationFilterCriteria criteria,
            int limit,
            Instant evaluationTime
    ) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, true);
        MapSqlParameterSource params = copyParams(filter.params());
        params.addValue("limit", limit);

        String sql = """
                SELECT
                    s.id,
                    s.name,
                    s.latitude,
                    s.longitude,
                    s.timezone,
                    s.status::text AS status,
                    s.bookable,
                    agg.service_types,
                    agg.max_power_kw
                FROM stations s
                LEFT JOIN LATERAL (
                    SELECT
                        ARRAY_AGG(DISTINCT ss.service_type::text) AS service_types,
                        MAX(cc.max_power_kw) AS max_power_kw
                    FROM station_services ss
                    LEFT JOIN charging_capabilities cc ON cc.station_service_id = ss.id
                    WHERE ss.station_id = s.id
                ) agg ON TRUE
                """ + " " + filter.whereClause() + " ORDER BY s.id ASC LIMIT :limit";

        return jdbcTemplate.query(sql, params, MAP_PIN_ROW_MAPPER);
    }

    public long countNearbyStations(
            GeoPoint origin,
            int radiusMeters,
            StationFilterCriteria criteria,
            Instant evaluationTime
    ) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, true);
        MapSqlParameterSource params = copyParams(filter.params());
        addNearbyParams(params, origin, radiusMeters);

        String sql = "SELECT COUNT(*) FROM stations s " + filter.whereClause() + NEARBY_PREDICATE;
        Long count = jdbcTemplate.queryForObject(sql, params, Long.class);

        return count != null ? count : 0L;
    }

    public List<StationCoreRow> findNearbyStationsPage(
            GeoPoint origin,
            int radiusMeters,
            StationFilterCriteria criteria,
            int page,
            int size,
            Instant evaluationTime
    ) {
        SqlFilterFragment filter = filterSqlBuilder.buildWhereClause(criteria, evaluationTime, true);
        MapSqlParameterSource params = copyParams(filter.params());
        addNearbyParams(params, origin, radiusMeters);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);

        String sql = "SELECT " + BASE_SELECT_COLUMNS + ", " + DISTANCE_EXPRESSION
                + " FROM stations s"
                + " LEFT JOIN administrative_areas aa ON aa.id = s.administrative_area_id "
                + filter.whereClause()
                + NEARBY_PREDICATE
                + " ORDER BY distance_meters ASC, s.id ASC"
                + " LIMIT :limit OFFSET :offset";

        return jdbcTemplate.query(sql, params, NEARBY_CORE_MAPPER);
    }

    static String resolveOrderByClause(StationSort sort) {
        return switch (sort.field()) {
            case NAME -> sort.direction() == SortDirection.ASC
                    ? "ORDER BY s.name ASC, s.id ASC"
                    : "ORDER BY s.name DESC, s.id ASC";
            case MAX_POWER_KW -> sort.direction() == SortDirection.DESC
                    ? "ORDER BY mp.max_power_kw DESC NULLS LAST, s.id ASC"
                    : "ORDER BY mp.max_power_kw ASC NULLS LAST, s.id ASC";
            case UPDATED_AT -> sort.direction() == SortDirection.DESC
                    ? "ORDER BY s.updated_at DESC, s.id ASC"
                    : "ORDER BY s.updated_at ASC, s.id ASC";
        };
    }

    private static void addNearbyParams(MapSqlParameterSource params, GeoPoint origin, int radiusMeters) {
        params.addValue("originLon", origin.longitude());
        params.addValue("originLat", origin.latitude());
        params.addValue("radiusMeters", radiusMeters);
    }

    private static MapSqlParameterSource copyParams(MapSqlParameterSource source) {
        MapSqlParameterSource copy = new MapSqlParameterSource();
        copy.addValues(source.getValues());
        return copy;
    }

    private static List<StationServiceType> readServiceTypes(Array sqlArray) throws SQLException {
        if (sqlArray == null) {
            return List.of();
        }

        Object raw = sqlArray.getArray();
        if (!(raw instanceof Object[] values) || values.length == 0) {
            return List.of();
        }

        Set<StationServiceType> types = EnumSet.noneOf(StationServiceType.class);
        for (Object value : values) {
            if (value != null) {
                types.add(StationServiceType.valueOf(value.toString()));
            }
        }

        return List.copyOf(types);
    }

    public record StationMapPinRow(
            UUID id,
            String name,
            BigDecimal latitude,
            BigDecimal longitude,
            String timezone,
            StationStatus status,
            boolean bookable,
            List<StationServiceType> serviceTypes,
            BigDecimal maximumPowerKw
    ) {
    }
}

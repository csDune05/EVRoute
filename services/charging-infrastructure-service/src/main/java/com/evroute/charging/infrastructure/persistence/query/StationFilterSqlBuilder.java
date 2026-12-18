package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.constants.VietnameseTextNormalizer;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

@Component
public class StationFilterSqlBuilder {

    private static final String STATION_LOCAL_TS =
            "(:evalTime AT TIME ZONE COALESCE(NULLIF(s.timezone, ''), '" + GeoConstants.DEFAULT_TIMEZONE + "'))";

    private static final String STATION_LOCAL_TIME = "(" + STATION_LOCAL_TS + ")::time";

    private static final String TODAY_DOW_NAME =
            "(ARRAY['MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY'])"
                    + "[EXTRACT(ISODOW FROM " + STATION_LOCAL_TS + ")::int]";

    private static final String YESTERDAY_DOW_NAME =
            "(ARRAY['SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'])"
                    + "[EXTRACT(ISODOW FROM " + STATION_LOCAL_TS + ")::int]";

    private static final String HAS_OPENING_HOURS_SQL =
            "EXISTS (SELECT 1 FROM station_opening_periods sop_any WHERE sop_any.station_id = s.id)";

    private static final String IS_OPEN_NOW_SQL = """
            EXISTS (
                SELECT 1
                FROM station_opening_periods sop
                WHERE sop.station_id = s.id
                  AND (
                      (
                          sop.day_of_week::text = %s
                          AND (
                              sop.period_type::text = 'OPEN_24_HOURS'
                              OR (
                                  sop.period_type::text = 'TIME_RANGE'
                                  AND (
                                      (sop.opens_at < sop.closes_at
                                          AND %s >= sop.opens_at
                                          AND %s < sop.closes_at)
                                      OR (sop.opens_at > sop.closes_at
                                          AND %s >= sop.opens_at)
                                  )
                              )
                          )
                      )
                      OR (
                          sop.day_of_week::text = %s
                          AND sop.period_type::text = 'TIME_RANGE'
                          AND sop.opens_at > sop.closes_at
                          AND %s < sop.closes_at
                      )
                  )
            )
            """.formatted(
            TODAY_DOW_NAME,
            STATION_LOCAL_TIME,
            STATION_LOCAL_TIME,
            STATION_LOCAL_TIME,
            YESTERDAY_DOW_NAME,
            STATION_LOCAL_TIME
    );

    public SqlFilterFragment buildWhereClause(
            StationFilterCriteria criteria,
            Instant evaluationTime,
            boolean requireCoordinates
    ) {
        StringBuilder where = new StringBuilder("WHERE 1=1");
        MapSqlParameterSource params = new MapSqlParameterSource();

        if (evaluationTime != null) {
            params.addValue("evalTime", OffsetDateTime.ofInstant(evaluationTime, ZoneOffset.UTC));
        }

        List<String> statusNames = criteria.statuses().stream()
                .map(StationStatus::name)
                .toList();
        where.append(" AND s.status::text IN (:statuses)");
        params.addValue("statuses", statusNames);

        if (requireCoordinates) {
            where.append(" AND s.geom IS NOT NULL");
        }

        if (criteria.bookable() != null) {
            where.append(" AND s.bookable = :bookable");
            params.addValue("bookable", criteria.bookable());
        }

        appendBoundingBox(where, params, criteria.boundingBox());
        appendAdministrativeAreas(where, params, criteria.administrativeAreaIds());
        appendSearchQuery(where, params, criteria.normalizedSearchQuery());
        appendServiceAndCapabilityAndPriceFilters(where, params, criteria);
        appendOpeningNowFilter(where, criteria.openNow(), criteria.includeUnknownOpeningHours());

        return new SqlFilterFragment(where.toString(), params);
    }

    public String buildServiceScopeClause(StationFilterCriteria criteria) {
        if (!criteria.hasServiceOrCapabilityOrPriceFilter()) {
            return "";
        }

        StringBuilder clause = new StringBuilder();
        if (!criteria.operatorIds().isEmpty()) {
            clause.append(" AND ss.operator_id IN (:operatorIds)");
        }
        if (!criteria.serviceTypes().isEmpty()) {
            clause.append(" AND ss.service_type::text IN (:serviceTypes)");
        }
        if (criteria.hasChargingCapabilityFilter()) {
            clause.append(" AND EXISTS (SELECT 1 FROM charging_capabilities cc")
                    .append(" LEFT JOIN connector_types ct ON ct.id = cc.connector_type_id")
                    .append(" WHERE cc.station_service_id = ss.id")
                    .append(buildCapabilityScopeClause(criteria))
                    .append(")");
        }

        return clause.toString();
    }

    public String buildCapabilityScopeClause(StationFilterCriteria criteria) {
        if (!criteria.hasChargingCapabilityFilter()) {
            return "";
        }

        StringBuilder clause = new StringBuilder();
        if (!criteria.connectorTypeCodes().isEmpty()) {
            clause.append(" AND UPPER(ct.code) IN (:connectorTypeCodes)");
        }
        if (!criteria.currentTypes().isEmpty()) {
            clause.append(" AND cc.current_type::text IN (:currentTypes)");
        }
        if (criteria.minPowerKw() != null) {
            clause.append(" AND cc.max_power_kw >= :minPowerKw");
        }
        if (criteria.maxPowerKw() != null) {
            clause.append(" AND cc.max_power_kw <= :maxPowerKw");
        }

        return clause.toString();
    }

    private static void appendBoundingBox(
            StringBuilder where,
            MapSqlParameterSource params,
            BoundingBox bbox
    ) {
        if (bbox == null) {
            return;
        }

        where.append(" AND s.geom IS NOT NULL")
                .append(" AND ST_Intersects(s.geom,")
                .append(" ST_MakeEnvelope(:bboxMinLon, :bboxMinLat, :bboxMaxLon, :bboxMaxLat, ")
                .append(GeoConstants.SRID_WGS84)
                .append("))");

        params.addValue("bboxMinLon", bbox.minLongitude());
        params.addValue("bboxMinLat", bbox.minLatitude());
        params.addValue("bboxMaxLon", bbox.maxLongitude());
        params.addValue("bboxMaxLat", bbox.maxLatitude());
    }

    private static void appendAdministrativeAreas(
            StringBuilder where,
            MapSqlParameterSource params,
            List<Integer> areaIds
    ) {
        if (areaIds.isEmpty()) {
            return;
        }

        where.append(" AND s.administrative_area_id IN (:administrativeAreaIds)");
        params.addValue("administrativeAreaIds", areaIds);
    }

    private static void appendSearchQuery(
            StringBuilder where,
            MapSqlParameterSource params,
            String normalizedSearchQuery
    ) {
        if (normalizedSearchQuery == null || normalizedSearchQuery.isBlank()) {
            return;
        }

        String escaped = VietnameseTextNormalizer.escapeLikePattern(normalizedSearchQuery);
        where.append("""
                 AND (
                     regexp_replace(
                         translate(lower(s.name), :vnAccented, :vnAscii), '\\s+', ' ', 'g'
                     ) LIKE :searchPattern ESCAPE '\\'
                     OR regexp_replace(
                         translate(lower(s.address_text), :vnAccented, :vnAscii), '\\s+', ' ', 'g'
                     ) LIKE :searchPattern ESCAPE '\\'
                 )
                """);

        params.addValue("vnAccented", VietnameseTextNormalizer.SQL_VIETNAMESE_ACCENTED);
        params.addValue("vnAscii", VietnameseTextNormalizer.SQL_VIETNAMESE_ASCII);
        params.addValue("searchPattern", "%" + escaped + "%");
    }

    private static void appendServiceAndCapabilityAndPriceFilters(
            StringBuilder where,
            MapSqlParameterSource params,
            StationFilterCriteria criteria
    ) {
        if (!criteria.hasServiceOrCapabilityOrPriceFilter()) {
            return;
        }

        where.append(" AND EXISTS (SELECT 1 FROM station_services ss WHERE ss.station_id = s.id");

        if (!criteria.operatorIds().isEmpty()) {
            where.append(" AND ss.operator_id IN (:operatorIds)");
            params.addValue("operatorIds", criteria.operatorIds());
        }

        if (!criteria.serviceTypes().isEmpty()) {
            List<String> types = criteria.serviceTypes().stream()
                    .map(StationServiceType::name)
                    .toList();
            where.append(" AND ss.service_type::text IN (:serviceTypes)");
            params.addValue("serviceTypes", types);
        }

        if (criteria.hasChargingCapabilityFilter()) {
            where.append(" AND EXISTS (SELECT 1 FROM charging_capabilities cc")
                    .append(" LEFT JOIN connector_types ct ON ct.id = cc.connector_type_id")
                    .append(" WHERE cc.station_service_id = ss.id");

            if (!criteria.connectorTypeCodes().isEmpty()) {
                List<String> upperCodes = criteria.connectorTypeCodes().stream()
                        .map(code -> code.trim().toUpperCase(Locale.ROOT))
                        .toList();
                where.append(" AND UPPER(ct.code) IN (:connectorTypeCodes)");
                params.addValue("connectorTypeCodes", upperCodes);
            }

            if (!criteria.currentTypes().isEmpty()) {
                List<String> currentTypes = criteria.currentTypes().stream()
                        .map(ChargingCurrentType::name)
                        .toList();
                where.append(" AND cc.current_type::text IN (:currentTypes)");
                params.addValue("currentTypes", currentTypes);
            }

            if (criteria.minPowerKw() != null) {
                where.append(" AND cc.max_power_kw >= :minPowerKw");
                params.addValue("minPowerKw", criteria.minPowerKw());
            }

            if (criteria.maxPowerKw() != null) {
                where.append(" AND cc.max_power_kw <= :maxPowerKw");
                params.addValue("maxPowerKw", criteria.maxPowerKw());
            }

            where.append(")");
        }

        appendPriceFilters(where, params, criteria);

        where.append(")");
    }

    private static void appendPriceFilters(
            StringBuilder where,
            MapSqlParameterSource params,
            StationFilterCriteria criteria
    ) {
        if (criteria.servicePriceType() != null) {
            where.append(" AND EXISTS (SELECT 1 FROM service_prices sp")
                    .append(" WHERE sp.station_service_id = ss.id")
                    .append(" AND sp.price_type::text = :priceType");
            params.addValue("priceType", criteria.servicePriceType().name());

            if (criteria.maxPriceAmount() != null) {
                where.append(" AND sp.amount <= :maxPriceAmount");
                params.addValue("maxPriceAmount", criteria.maxPriceAmount());
            }

            where.append("""
                     AND (
                         sp.start_time IS NULL
                         OR sp.end_time IS NULL
                         OR sp.start_time = sp.end_time
                         OR (sp.start_time < sp.end_time AND %s >= sp.start_time AND %s < sp.end_time)
                         OR (sp.start_time > sp.end_time AND (%s >= sp.start_time OR %s < sp.end_time))
                     )
                    """.formatted(
                    STATION_LOCAL_TIME,
                    STATION_LOCAL_TIME,
                    STATION_LOCAL_TIME,
                    STATION_LOCAL_TIME
            ));
            where.append(")");
        }

        if (Boolean.TRUE.equals(criteria.hasPrice())) {
            where.append(" AND EXISTS (SELECT 1 FROM service_prices sp_any")
                    .append(" WHERE sp_any.station_service_id = ss.id)");
        } else if (Boolean.FALSE.equals(criteria.hasPrice())) {
            where.append(" AND NOT EXISTS (SELECT 1 FROM service_prices sp_any")
                    .append(" WHERE sp_any.station_service_id = ss.id)");
        }
    }

    private static void appendOpeningNowFilter(
            StringBuilder where,
            Boolean openNow,
            boolean includeUnknownOpeningHours
    ) {
        if (openNow == null) {
            return;
        }

        if (Boolean.TRUE.equals(openNow)) {
            if (includeUnknownOpeningHours) {
                where.append(" AND (")
                        .append(IS_OPEN_NOW_SQL)
                        .append(" OR NOT ")
                        .append(HAS_OPENING_HOURS_SQL)
                        .append(")");
            } else {
                where.append(" AND ").append(IS_OPEN_NOW_SQL);
            }
        } else {
            where.append(" AND ")
                    .append(HAS_OPENING_HOURS_SQL)
                    .append(" AND NOT ")
                    .append(IS_OPEN_NOW_SQL);
        }
    }

    public record SqlFilterFragment(
            String whereClause,
            MapSqlParameterSource params
    ) {
    }
}

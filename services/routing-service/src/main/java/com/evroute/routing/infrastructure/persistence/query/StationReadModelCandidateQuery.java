package com.evroute.routing.infrastructure.persistence.query;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.ChargingCurrentType;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.OpeningPeriodRule;
import com.evroute.routing.domain.model.valueobject.PriceRule;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class StationReadModelCandidateQuery {

    private static final String BASE_SELECT_CAR = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                car_node_id AS target_node_id,
                car_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND car_node_id IS NOT NULL
              AND ST_DWithin(
                  geom::geography,
                  ST_SetSRID(ST_MakePoint(:lon, :lat), :srid)::geography,
                  :radiusMeters
              )
            """;

    private static final String BASE_SELECT_MOTORCYCLE = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                motorcycle_node_id AS target_node_id,
                motorcycle_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND motorcycle_node_id IS NOT NULL
              AND ST_DWithin(
                  geom::geography,
                  ST_SetSRID(ST_MakePoint(:lon, :lat), :srid)::geography,
                  :radiusMeters
              )
            """;

    private static final String ORDER_AND_LIMIT = """
            ORDER BY geom <-> ST_SetSRID(ST_MakePoint(:lon, :lat), :srid), station_id ASC
            LIMIT :maxCandidates
            """;

    private static final String BASE_CORRIDOR_CAR = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                car_node_id AS target_node_id,
                car_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND car_node_id IS NOT NULL
              AND ST_DWithin(
                  geom::geography,
                  ST_GeomFromText(:corridorWkt, :srid)::geography,
                  :corridorBufferMeters
              )
            """;

    private static final String BASE_CORRIDOR_MOTORCYCLE = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                motorcycle_node_id AS target_node_id,
                motorcycle_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND motorcycle_node_id IS NOT NULL
              AND ST_DWithin(
                  geom::geography,
                  ST_GeomFromText(:corridorWkt, :srid)::geography,
                  :corridorBufferMeters
              )
            """;

    private static final String CORRIDOR_ORDER_AND_LIMIT = """
            ORDER BY ST_Distance(
                geom::geography,
                ST_GeomFromText(:corridorWkt, :srid)::geography
            ) ASC, station_id ASC
            LIMIT :maxCandidates
            """;

    private static final String FIND_BY_IDS_CAR = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                car_node_id AS target_node_id,
                car_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND car_node_id IS NOT NULL
              AND station_id = ANY(
                  ARRAY(SELECT jsonb_array_elements_text(CAST(:stationIdsJson AS jsonb))::uuid)
              )
            """;

    private static final String FIND_BY_IDS_MOTORCYCLE = """
            SELECT
                station_id,
                name,
                address,
                latitude,
                longitude,
                status,
                bookable,
                timezone,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json::text AS opening_periods_json,
                services_json::text AS services_json,
                motorcycle_node_id AS target_node_id,
                motorcycle_snap_distance_m AS snap_distance_m,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at
            FROM routing.station_read_model
            WHERE profile_synced = true
              AND status = 'ACTIVE'
              AND geom IS NOT NULL
              AND motorcycle_node_id IS NOT NULL
              AND station_id = ANY(
                  ARRAY(SELECT jsonb_array_elements_text(CAST(:stationIdsJson AS jsonb))::uuid)
              )
            """;

    private static final int MAX_CORRIDOR_WKT_VERTICES = 80;

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public List<StationReadCandidate> findCandidatesWithinRadius(
            GeoPoint origin,
            VehicleProfileCode vehicleProfile,
            int searchRadiusMeters,
            StationCandidateFilter filter,
            int maxCandidates
    ) {
        StringBuilder sql = new StringBuilder(
                vehicleProfile == VehicleProfileCode.MOTORCYCLE ? BASE_SELECT_MOTORCYCLE : BASE_SELECT_CAR
        );
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("lon", origin.longitude())
                .addValue("lat", origin.latitude())
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("radiusMeters", searchRadiusMeters)
                .addValue("maxCandidates", maxCandidates);

        appendFilterClauses(sql, params, filter);
        sql.append(ORDER_AND_LIMIT);

        return jdbcTemplate.query(sql.toString(), params, this::mapRow);
    }

    public List<StationReadCandidate> findCandidatesAlongCorridor(
            GeoLineString corridorLine,
            VehicleProfileCode vehicleProfile,
            int corridorBufferMeters,
            StationCandidateFilter filter,
            int maxCandidates
    ) {
        String corridorWkt = WktLineStringParser.toSimplifiedWkt(corridorLine, MAX_CORRIDOR_WKT_VERTICES);
        if (corridorWkt == null) {
            return List.of();
        }

        StringBuilder sql = new StringBuilder(
                vehicleProfile == VehicleProfileCode.MOTORCYCLE ? BASE_CORRIDOR_MOTORCYCLE : BASE_CORRIDOR_CAR
        );
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("corridorWkt", corridorWkt)
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("corridorBufferMeters", corridorBufferMeters)
                .addValue("maxCandidates", maxCandidates);

        appendFilterClauses(sql, params, filter);
        sql.append(CORRIDOR_ORDER_AND_LIMIT);

        return jdbcTemplate.query(sql.toString(), params, this::mapRow);
    }

    public List<StationReadCandidate> findByIds(
            List<UUID> stationIds,
            VehicleProfileCode vehicleProfile
    ) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        List<String> idStrings = stationIds.stream().map(UUID::toString).toList();
        String sql = vehicleProfile == VehicleProfileCode.MOTORCYCLE ? FIND_BY_IDS_MOTORCYCLE : FIND_BY_IDS_CAR;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stationIdsJson", objectMapper.writeValueAsString(idStrings));

        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    private void appendFilterClauses(
            StringBuilder sql,
            MapSqlParameterSource params,
            StationCandidateFilter filter
    ) {
        if (filter.excludeLowConfidenceCoordinates()) {
            sql.append("  AND coordinate_confidence_low = false\n");
        }
        if (filter.bookableOnly()) {
            sql.append("  AND bookable = true\n");
        }
        if (!filter.serviceTypes().isEmpty()) {
            List<String> values = filter.serviceTypes().stream().map(Enum::name).toList();
            sql.append("  AND service_types && ARRAY(SELECT jsonb_array_elements_text(CAST(:serviceTypesJson AS jsonb)))\n");
            params.addValue("serviceTypesJson", objectMapper.writeValueAsString(values));
        }
        if (!filter.connectorTypeCodes().isEmpty()) {
            sql.append("  AND connector_type_codes && ARRAY(SELECT jsonb_array_elements_text(CAST(:connectorCodesJson AS jsonb)))\n");
            params.addValue("connectorCodesJson", objectMapper.writeValueAsString(filter.connectorTypeCodes()));
        }
        if (!filter.currentTypes().isEmpty()) {
            List<String> values = filter.currentTypes().stream().map(Enum::name).toList();
            sql.append("  AND current_types && ARRAY(SELECT jsonb_array_elements_text(CAST(:currentTypesJson AS jsonb)))\n");
            params.addValue("currentTypesJson", objectMapper.writeValueAsString(values));
        }
        if (filter.minPowerKw() != null) {
            sql.append("  AND maximum_power_kw IS NOT NULL AND maximum_power_kw >= :minPowerKw\n");
            params.addValue("minPowerKw", filter.minPowerKw());
        }
    }

    private StationReadCandidate mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new StationReadCandidate(
                getUuid(rs, "station_id"),
                rs.getString("name"),
                rs.getString("address"),
                new GeoPoint(rs.getDouble("latitude"), rs.getDouble("longitude")),
                StationStatus.fromCode(rs.getString("status")),
                rs.getBoolean("bookable"),
                rs.getString("timezone"),
                parseServiceTypes(getStringArray(rs, "service_types")),
                getStringArray(rs, "connector_type_codes"),
                parseCurrentTypes(getStringArray(rs, "current_types")),
                rs.getBigDecimal("maximum_power_kw"),
                rs.getBoolean("opening_hours_known"),
                parseOpeningPeriods(rs.getString("opening_periods_json")),
                parsePriceRules(rs.getString("services_json")),
                rs.getLong("target_node_id"),
                getDoubleOrZero(rs, "snap_distance_m"),
                AvailabilityState.fromCode(rs.getString("overall_availability_state")),
                getNullableInt(rs, "total_operational_ports"),
                getNullableInt(rs, "total_available_ports"),
                getNullableInt(rs, "total_operational_swap_slots"),
                getNullableInt(rs, "total_ready_batteries"),
                getNullableInstant(rs, "availability_observed_at")
        );
    }

    private List<OpeningPeriodRule> parseOpeningPeriods(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }

        try {
            JsonNode root = objectMapper.readTree(json);
            if (!root.isArray()) {
                return List.of();
            }

            List<OpeningPeriodRule> result = new ArrayList<>(root.size());
            for (JsonNode node : root) {
                String dayOfWeek = textOrNull(node, "dayOfWeek");
                String type = textOrNull(node, "type");
                if (dayOfWeek != null && type != null) {
                    result.add(new OpeningPeriodRule(
                            dayOfWeek,
                            node.path("periodNumber").asInt(1),
                            type,
                            parseLocalTime(textOrNull(node, "opensAt")),
                            parseLocalTime(textOrNull(node, "closesAt"))
                    ));
                }
            }

            return result;
        } catch (Exception ex) {
            log.warn("Failed to parse opening_periods_json for candidate", ex);
            return List.of();
        }
    }

    private List<PriceRule> parsePriceRules(String servicesJson) {
        if (servicesJson == null || servicesJson.isBlank()) {
            return List.of();
        }

        try {
            JsonNode services = objectMapper.readTree(servicesJson);
            if (!services.isArray()) {
                return List.of();
            }

            List<PriceRule> rules = new ArrayList<>();
            for (JsonNode service : services) {
                String status = textOrNull(service, "serviceStatus");
                if (status != null && !"ACTIVE".equalsIgnoreCase(status)) {
                    continue;
                }

                JsonNode priceNodes = service.path("priceRules");
                if (!priceNodes.isArray()) {
                    continue;
                }

                for (JsonNode priceNode : priceNodes) {
                    PriceRule parsed = parseSinglePriceRule(priceNode);
                    if (parsed != null) {
                        rules.add(parsed);
                    }
                }
            }

            return rules;
        } catch (Exception ex) {
            log.warn("Failed to parse services_json priceRules for candidate", ex);
            return List.of();
        }
    }

    private static PriceRule parseSinglePriceRule(JsonNode node) {
        String rawType = textOrNull(node, "priceType");
        String currency = textOrNull(node, "currency");
        JsonNode amountNode = node.get("amount");
        if (rawType == null || currency == null || amountNode == null || amountNode.isNull()) {
            return null;
        }

        try {
            ServicePriceType priceType = ServicePriceType.valueOf(rawType.trim().toUpperCase(Locale.ROOT));
            BigDecimal amount = amountNode.decimalValue();

            return new PriceRule(
                    priceType,
                    amount,
                    currency.trim(),
                    parseLocalTime(textOrNull(node, "startTime")),
                    parseLocalTime(textOrNull(node, "endTime"))
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    private static List<StationServiceType> parseServiceTypes(List<String> rawValues) {
        List<StationServiceType> result = new ArrayList<>(rawValues.size());
        for (String raw : rawValues) {
            try {
                result.add(StationServiceType.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
            } catch (Exception ignored) {
                // Skip unknown future service type values cleanly.
            }
        }

        return result;
    }

    private static List<ChargingCurrentType> parseCurrentTypes(List<String> rawValues) {
        List<ChargingCurrentType> result = new ArrayList<>(rawValues.size());
        for (String raw : rawValues) {
            try {
                result.add(ChargingCurrentType.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
            } catch (Exception ignored) {
                result.add(ChargingCurrentType.UNKNOWN);
            }
        }

        return result;
    }

    private static List<String> getStringArray(ResultSet rs, String column) throws SQLException {
        Array sqlArray = rs.getArray(column);
        if (sqlArray == null) {
            return List.of();
        }

        Object raw = sqlArray.getArray();
        if (raw instanceof Object[] elements) {
            List<String> list = new ArrayList<>(elements.length);
            for (Object element : elements) {
                if (element != null) {
                    list.add(element.toString());
                }
            }
            return list;
        }

        return List.of();
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode child = node.get(field);

        return (child == null || child.isNull()) ? null : child.asString();
    }

    private static LocalTime parseLocalTime(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static UUID getUuid(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);

        return value instanceof UUID uuid ? uuid : UUID.fromString(value.toString());
    }

    private static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);

        return value instanceof Number number ? number.intValue() : null;
    }

    private static double getDoubleOrZero(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);

        return value instanceof Number number ? number.doubleValue() : 0.0;
    }

    private static Instant getNullableInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);

        return value == null ? null : value.toInstant();
    }
}

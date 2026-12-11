package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.SwapCapabilityRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StationBatchQuery {

    private static final String SERVICES_SQL = """
            SELECT
                ss.id AS service_id,
                ss.station_id,
                op.id AS operator_id,
                op.name AS operator_name,
                ss.service_type::text AS service_type,
                ss.status::text AS status,
                ss.status_updated_at,
                ss.created_at,
                ss.updated_at
            FROM station_services ss
            JOIN operators op ON op.id = ss.operator_id
            WHERE ss.station_id IN (:stationIds)
            ORDER BY op.name ASC, ss.service_type::text ASC, ss.id ASC
            """;

    private static final String CHARGING_CAPABILITIES_SQL = """
            SELECT
                cc.id,
                cc.station_service_id,
                ss.station_id,
                ct.code AS connector_code,
                ct.display_name AS connector_display_name,
                cc.current_type::text AS current_type,
                cc.max_power_kw,
                cc.total_charger_count,
                cc.operational_charger_count,
                cc.total_port_count,
                cc.operational_port_count,
                cc.available_port_count,
                cc.availability_observed_at,
                cc.created_at,
                cc.updated_at
            FROM charging_capabilities cc
            JOIN station_services ss ON ss.id = cc.station_service_id
            LEFT JOIN connector_types ct ON ct.id = cc.connector_type_id
            WHERE ss.station_id IN (:stationIds)
            ORDER BY cc.max_power_kw DESC NULLS LAST, ct.display_name ASC NULLS LAST, cc.id ASC
            """;

    private static final String SWAP_CAPABILITIES_SQL = """
            SELECT
                sc.id,
                sc.station_service_id,
                ss.station_id,
                sc.compatible_battery_type,
                sc.battery_capacity_kwh,
                sc.total_cabinet_count,
                sc.operational_cabinet_count,
                sc.total_slot_count,
                sc.operational_slot_count,
                sc.ready_battery_count,
                sc.availability_observed_at,
                sc.created_at,
                sc.updated_at
            FROM swap_capabilities sc
            JOIN station_services ss ON ss.id = sc.station_service_id
            WHERE ss.station_id IN (:stationIds)
            ORDER BY sc.battery_capacity_kwh DESC NULLS LAST, sc.id ASC
            """;

    private static final String PRICES_SQL = """
            SELECT
                sp.id,
                sp.station_service_id,
                ss.station_id,
                sp.price_type::text AS price_type,
                sp.amount,
                sp.currency,
                sp.start_time,
                sp.end_time,
                sp.description,
                sp.updated_at
            FROM service_prices sp
            JOIN station_services ss ON ss.id = sp.station_service_id
            WHERE ss.station_id IN (:stationIds)
            ORDER BY sp.price_type::text ASC, sp.start_time ASC NULLS FIRST, sp.amount ASC, sp.id ASC
            """;

    private static final String OPENING_PERIODS_SQL = """
            SELECT
                sop.station_id,
                sop.day_of_week::text AS day_of_week,
                sop.period_no,
                sop.period_type::text AS period_type,
                sop.opens_at,
                sop.closes_at
            FROM station_opening_periods sop
            WHERE sop.station_id IN (:stationIds)
            ORDER BY sop.station_id ASC, sop.period_no ASC
            """;

    private static final RowMapper<StationServiceRow> SERVICE_ROW_MAPPER = (rs, rowNum) ->
            new StationServiceRow(
                    StationQueryRows.readUuid(rs, "service_id"),
                    StationQueryRows.readUuid(rs, "station_id"),
                    StationQueryRows.readUuid(rs, "operator_id"),
                    rs.getString("operator_name"),
                    StationServiceType.valueOf(rs.getString("service_type")),
                    StationServiceStatus.valueOf(rs.getString("status")),
                    StationQueryRows.readInstant(rs, "status_updated_at"),
                    StationQueryRows.readInstant(rs, "created_at"),
                    StationQueryRows.readInstant(rs, "updated_at")
            );

    private static final RowMapper<ChargingCapabilityRow> CHARGING_ROW_MAPPER = (rs, rowNum) ->
            new ChargingCapabilityRow(
                    StationQueryRows.readUuid(rs, "id"),
                    StationQueryRows.readUuid(rs, "station_service_id"),
                    StationQueryRows.readUuid(rs, "station_id"),
                    rs.getString("connector_code"),
                    rs.getString("connector_display_name"),
                    ChargingCurrentType.valueOf(rs.getString("current_type")),
                    rs.getBigDecimal("max_power_kw"),
                    StationQueryRows.readNullableInt(rs, "total_charger_count"),
                    StationQueryRows.readNullableInt(rs, "operational_charger_count"),
                    StationQueryRows.readNullableInt(rs, "total_port_count"),
                    StationQueryRows.readNullableInt(rs, "operational_port_count"),
                    StationQueryRows.readNullableInt(rs, "available_port_count"),
                    StationQueryRows.readInstant(rs, "availability_observed_at"),
                    StationQueryRows.readInstant(rs, "created_at"),
                    StationQueryRows.readInstant(rs, "updated_at")
            );

    private static final RowMapper<SwapCapabilityRow> SWAP_ROW_MAPPER = (rs, rowNum) ->
            new SwapCapabilityRow(
                    StationQueryRows.readUuid(rs, "id"),
                    StationQueryRows.readUuid(rs, "station_service_id"),
                    StationQueryRows.readUuid(rs, "station_id"),
                    rs.getString("compatible_battery_type"),
                    rs.getBigDecimal("battery_capacity_kwh"),
                    StationQueryRows.readNullableInt(rs, "total_cabinet_count"),
                    StationQueryRows.readNullableInt(rs, "operational_cabinet_count"),
                    StationQueryRows.readNullableInt(rs, "total_slot_count"),
                    StationQueryRows.readNullableInt(rs, "operational_slot_count"),
                    StationQueryRows.readNullableInt(rs, "ready_battery_count"),
                    StationQueryRows.readInstant(rs, "availability_observed_at"),
                    StationQueryRows.readInstant(rs, "created_at"),
                    StationQueryRows.readInstant(rs, "updated_at")
            );

    private static final RowMapper<ServicePriceRow> PRICE_ROW_MAPPER = (rs, rowNum) ->
            new ServicePriceRow(
                    StationQueryRows.readUuid(rs, "id"),
                    StationQueryRows.readUuid(rs, "station_service_id"),
                    StationQueryRows.readUuid(rs, "station_id"),
                    ServicePriceType.valueOf(rs.getString("price_type")),
                    rs.getBigDecimal("amount"),
                    rs.getString("currency"),
                    StationQueryRows.readLocalTime(rs, "start_time"),
                    StationQueryRows.readLocalTime(rs, "end_time"),
                    rs.getString("description"),
                    StationQueryRows.readInstant(rs, "updated_at")
            );

    private static final RowMapper<OpeningPeriodRow> OPENING_ROW_MAPPER = (rs, rowNum) ->
            new OpeningPeriodRow(
                    StationQueryRows.readUuid(rs, "station_id"),
                    DayOfWeekCode.valueOf(rs.getString("day_of_week")),
                    rs.getInt("period_no"),
                    OpeningPeriodType.valueOf(rs.getString("period_type")),
                    StationQueryRows.readLocalTime(rs, "opens_at"),
                    StationQueryRows.readLocalTime(rs, "closes_at")
            );

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public List<StationServiceRow> findServicesByStationIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                SERVICES_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                SERVICE_ROW_MAPPER
        );
    }

    public List<ChargingCapabilityRow> findChargingCapabilitiesByStationIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                CHARGING_CAPABILITIES_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                CHARGING_ROW_MAPPER
        );
    }

    public List<SwapCapabilityRow> findSwapCapabilitiesByStationIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                SWAP_CAPABILITIES_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                SWAP_ROW_MAPPER
        );
    }

    public List<ServicePriceRow> findPricesByStationIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                PRICES_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                PRICE_ROW_MAPPER
        );
    }

    public List<OpeningPeriodRow> findOpeningPeriodsByStationIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                OPENING_PERIODS_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                OPENING_ROW_MAPPER
        );
    }
}

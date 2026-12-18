package com.evroute.routing.infrastructure.persistence.query;

import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationGraphSnap;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StationReadModelSyncQuery {

    private static final String FIND_SYNC_STATE_SQL = """
            SELECT
                station_id,
                profile_synced,
                latitude,
                longitude,
                car_node_id,
                car_snap_distance_m,
                motorcycle_node_id,
                motorcycle_snap_distance_m,
                snapped_at,
                last_profile_event_id,
                profile_occurred_at,
                last_availability_event_id,
                availability_occurred_at
            FROM routing.station_read_model
            WHERE station_id = :stationId
            """;

    private static final String UPSERT_PROFILE_SQL = """
            INSERT INTO routing.station_read_model (
                station_id,
                profile_synced,
                name,
                address,
                status,
                bookable,
                timezone,
                latitude,
                longitude,
                coordinate_confidence_low,
                administrative_area_id,
                administrative_area_name,
                service_types,
                connector_type_codes,
                current_types,
                maximum_power_kw,
                opening_hours_known,
                opening_periods_json,
                services_json,
                car_node_id,
                car_snap_distance_m,
                motorcycle_node_id,
                motorcycle_snap_distance_m,
                snapped_at,
                last_profile_event_id,
                profile_occurred_at,
                station_updated_at,
                created_at,
                updated_at
            ) VALUES (
                :stationId,
                true,
                :name,
                :address,
                :status,
                :bookable,
                :timezone,
                :latitude,
                :longitude,
                :coordinateConfidenceLow,
                :administrativeAreaId,
                :administrativeAreaName,
                ARRAY(SELECT jsonb_array_elements_text(CAST(:serviceTypesJson AS jsonb))),
                ARRAY(SELECT jsonb_array_elements_text(CAST(:connectorTypeCodesJson AS jsonb))),
                ARRAY(SELECT jsonb_array_elements_text(CAST(:currentTypesJson AS jsonb))),
                :maximumPowerKw,
                :openingHoursKnown,
                CAST(:openingPeriodsJson AS jsonb),
                CAST(:servicesJson AS jsonb),
                :carNodeId,
                :carSnapDistanceMeters,
                :motorcycleNodeId,
                :motorcycleSnapDistanceMeters,
                :snappedAt,
                :eventId,
                :occurredAt,
                :stationUpdatedAt,
                :now,
                :now
            )
            ON CONFLICT (station_id) DO UPDATE SET
                profile_synced = true,
                name = EXCLUDED.name,
                address = EXCLUDED.address,
                status = EXCLUDED.status,
                bookable = EXCLUDED.bookable,
                timezone = EXCLUDED.timezone,
                latitude = EXCLUDED.latitude,
                longitude = EXCLUDED.longitude,
                coordinate_confidence_low = EXCLUDED.coordinate_confidence_low,
                administrative_area_id = EXCLUDED.administrative_area_id,
                administrative_area_name = EXCLUDED.administrative_area_name,
                service_types = EXCLUDED.service_types,
                connector_type_codes = EXCLUDED.connector_type_codes,
                current_types = EXCLUDED.current_types,
                maximum_power_kw = EXCLUDED.maximum_power_kw,
                opening_hours_known = EXCLUDED.opening_hours_known,
                opening_periods_json = EXCLUDED.opening_periods_json,
                services_json = EXCLUDED.services_json,
                car_node_id = EXCLUDED.car_node_id,
                car_snap_distance_m = EXCLUDED.car_snap_distance_m,
                motorcycle_node_id = EXCLUDED.motorcycle_node_id,
                motorcycle_snap_distance_m = EXCLUDED.motorcycle_snap_distance_m,
                snapped_at = EXCLUDED.snapped_at,
                last_profile_event_id = EXCLUDED.last_profile_event_id,
                profile_occurred_at = EXCLUDED.profile_occurred_at,
                station_updated_at = EXCLUDED.station_updated_at,
                updated_at = EXCLUDED.updated_at
            WHERE (routing.station_read_model.last_profile_event_id IS NULL
                   OR routing.station_read_model.last_profile_event_id <> EXCLUDED.last_profile_event_id)
              AND (routing.station_read_model.profile_occurred_at IS NULL
                   OR EXCLUDED.profile_occurred_at >= routing.station_read_model.profile_occurred_at)
            """;

    private static final String UPSERT_AVAILABILITY_SQL = """
            INSERT INTO routing.station_read_model (
                station_id,
                profile_synced,
                status,
                overall_availability_state,
                total_operational_ports,
                total_available_ports,
                total_operational_swap_slots,
                total_ready_batteries,
                availability_observed_at,
                availability_services_json,
                last_availability_event_id,
                availability_occurred_at,
                created_at,
                updated_at
            ) VALUES (
                :stationId,
                false,
                :stationStatus,
                :overallState,
                :totalOperationalPorts,
                :totalAvailablePorts,
                :totalOperationalSwapSlots,
                :totalReadyBatteries,
                :availabilityObservedAt,
                CAST(:availabilityServicesJson AS jsonb),
                :eventId,
                :occurredAt,
                :now,
                :now
            )
            ON CONFLICT (station_id) DO UPDATE SET
                status = CASE
                    WHEN routing.station_read_model.profile_synced = false THEN EXCLUDED.status
                    ELSE routing.station_read_model.status
                END,
                overall_availability_state = EXCLUDED.overall_availability_state,
                total_operational_ports = EXCLUDED.total_operational_ports,
                total_available_ports = EXCLUDED.total_available_ports,
                total_operational_swap_slots = EXCLUDED.total_operational_swap_slots,
                total_ready_batteries = EXCLUDED.total_ready_batteries,
                availability_observed_at = EXCLUDED.availability_observed_at,
                availability_services_json = EXCLUDED.availability_services_json,
                last_availability_event_id = EXCLUDED.last_availability_event_id,
                availability_occurred_at = EXCLUDED.availability_occurred_at,
                updated_at = EXCLUDED.updated_at
            WHERE (routing.station_read_model.last_availability_event_id IS NULL
                   OR routing.station_read_model.last_availability_event_id <> EXCLUDED.last_availability_event_id)
              AND (routing.station_read_model.availability_occurred_at IS NULL
                   OR EXCLUDED.availability_occurred_at >= routing.station_read_model.availability_occurred_at)
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public Optional<StationSyncState> findSyncState(UUID stationId) {
        MapSqlParameterSource params = new MapSqlParameterSource("stationId", stationId);
        List<StationSyncState> rows = jdbcTemplate.query(FIND_SYNC_STATE_SQL, params, this::mapSyncState);

        return rows.stream().findFirst();
    }

    public boolean upsertStationProfile(StationProfileSyncPayload payload, StationGraphSnap snap, Instant now) {
        Double latitude = payload.location() != null ? payload.location().latitude() : null;
        Double longitude = payload.location() != null ? payload.location().longitude() : null;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stationId", payload.stationId())
                .addValue("name", payload.name(), Types.VARCHAR)
                .addValue("address", payload.address(), Types.VARCHAR)
                .addValue("status", payload.status().name(), Types.VARCHAR)
                .addValue("bookable", payload.bookable(), Types.BOOLEAN)
                .addValue("timezone", payload.timezone(), Types.VARCHAR)
                .addValue("latitude", latitude, Types.DOUBLE)
                .addValue("longitude", longitude, Types.DOUBLE)
                .addValue("coordinateConfidenceLow", payload.coordinateConfidenceLow(), Types.BOOLEAN)
                .addValue("administrativeAreaId", payload.administrativeAreaId(), Types.INTEGER)
                .addValue("administrativeAreaName", payload.administrativeAreaName(), Types.VARCHAR)
                .addValue("serviceTypesJson", toJsonArray(payload.serviceTypes()), Types.VARCHAR)
                .addValue("connectorTypeCodesJson", toJsonArray(payload.connectorTypeCodes()), Types.VARCHAR)
                .addValue("currentTypesJson", toJsonArray(payload.currentTypes()), Types.VARCHAR)
                .addValue("maximumPowerKw", payload.maximumPowerKw(), Types.NUMERIC)
                .addValue("openingHoursKnown", payload.openingHoursKnown(), Types.BOOLEAN)
                .addValue("openingPeriodsJson", payload.openingPeriodsJson(), Types.VARCHAR)
                .addValue("servicesJson", payload.servicesJson(), Types.VARCHAR)
                .addValue("carNodeId", snap.carNodeId(), Types.BIGINT)
                .addValue("carSnapDistanceMeters", snap.carSnapDistanceMeters(), Types.DOUBLE)
                .addValue("motorcycleNodeId", snap.motorcycleNodeId(), Types.BIGINT)
                .addValue("motorcycleSnapDistanceMeters", snap.motorcycleSnapDistanceMeters(), Types.DOUBLE)
                .addValue("snappedAt", toUtcOffsetDateTime(snap.snappedAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("eventId", payload.eventId())
                .addValue("occurredAt", toUtcOffsetDateTime(payload.occurredAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue(
                        "stationUpdatedAt",
                        toUtcOffsetDateTime(payload.stationUpdatedAt()),
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
                .addValue("now", toUtcOffsetDateTime(now), Types.TIMESTAMP_WITH_TIMEZONE);

        int affected = jdbcTemplate.update(UPSERT_PROFILE_SQL, params);

        return affected > 0;
    }

    public boolean upsertStationAvailability(StationAvailabilitySyncPayload payload, Instant now) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("stationId", payload.stationId())
                .addValue("stationStatus", payload.stationStatus().name(), Types.VARCHAR)
                .addValue("overallState", payload.overallState().name(), Types.VARCHAR)
                .addValue("totalOperationalPorts", payload.totalOperationalPorts(), Types.INTEGER)
                .addValue("totalAvailablePorts", payload.totalAvailablePorts(), Types.INTEGER)
                .addValue("totalOperationalSwapSlots", payload.totalOperationalSwapSlots(), Types.INTEGER)
                .addValue("totalReadyBatteries", payload.totalReadyBatteries(), Types.INTEGER)
                .addValue(
                        "availabilityObservedAt",
                        toUtcOffsetDateTime(payload.latestObservedAt()),
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
                .addValue("availabilityServicesJson", payload.availabilityServicesJson(), Types.VARCHAR)
                .addValue("eventId", payload.eventId())
                .addValue("occurredAt", toUtcOffsetDateTime(payload.occurredAt()), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("now", toUtcOffsetDateTime(now), Types.TIMESTAMP_WITH_TIMEZONE);

        int affected = jdbcTemplate.update(UPSERT_AVAILABILITY_SQL, params);

        return affected > 0;
    }

    private StationSyncState mapSyncState(ResultSet rs, int rowNum) throws SQLException {
        return new StationSyncState(
                getUuid(rs, "station_id"),
                rs.getBoolean("profile_synced"),
                getNullableDouble(rs, "latitude"),
                getNullableDouble(rs, "longitude"),
                getNullableLong(rs, "car_node_id"),
                getNullableDouble(rs, "car_snap_distance_m"),
                getNullableLong(rs, "motorcycle_node_id"),
                getNullableDouble(rs, "motorcycle_snap_distance_m"),
                getNullableInstant(rs, "snapped_at"),
                getUuid(rs, "last_profile_event_id"),
                getNullableInstant(rs, "profile_occurred_at"),
                getUuid(rs, "last_availability_event_id"),
                getNullableInstant(rs, "availability_occurred_at")
        );
    }

    private String toJsonArray(List<String> values) {
        return objectMapper.writeValueAsString(values == null ? List.of() : values);
    }

    private static OffsetDateTime toUtcOffsetDateTime(Instant instant) {
        return instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static UUID getUuid(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        if (value instanceof UUID uuid) {
            return uuid;
        }

        return value == null ? null : UUID.fromString(value.toString());
    }

    private static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);

        return value instanceof Number number ? number.longValue() : null;
    }

    private static Double getNullableDouble(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);

        return value instanceof Number number ? number.doubleValue() : null;
    }

    private static Instant getNullableInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime value = rs.getObject(column, OffsetDateTime.class);

        return value == null ? null : value.toInstant();
    }
}

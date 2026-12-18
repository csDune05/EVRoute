package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StationDetailQuery {

    private static final String FIND_BY_ID_SQL = """
            SELECT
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
            FROM stations s
            LEFT JOIN administrative_areas aa ON aa.id = s.administrative_area_id
            WHERE s.id = :stationId
            """;

    private static final RowMapper<StationCoreRow> STATION_CORE_MAPPER =
            (rs, rowNum) -> StationQueryRows.mapStationCoreRow(rs, false);

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public Optional<StationCoreRow> findStationCoreById(UUID stationId) {
        List<StationCoreRow> rows = jdbcTemplate.query(
                FIND_BY_ID_SQL,
                new MapSqlParameterSource("stationId", stationId),
                STATION_CORE_MAPPER
        );

        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.getFirst());
    }
}

package com.evroute.charging.infrastructure.persistence.query;

import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StationSnapshotQuery {

    private static final String FIND_CORES_WITH_NOTE_SQL = """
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
                s.updated_at,
                s.note
            FROM stations s
            LEFT JOIN administrative_areas aa ON aa.id = s.administrative_area_id
            WHERE s.id IN (:stationIds)
            ORDER BY s.id ASC
            """;

    private static final RowMapper<UUID> UUID_MAPPER =
            (rs, rowNum) -> StationQueryRows.readUuid(rs, "id");

    private static final RowMapper<StationSnapshotCoreRow> SNAPSHOT_CORE_MAPPER =
            (rs, rowNum) -> new StationSnapshotCoreRow(
                    StationQueryRows.mapStationCoreRow(rs, false),
                    rs.getString("note")
            );

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public List<UUID> findStationIdsPage(Set<StationStatus> statuses, UUID afterStationId, int batchSize) {
        StringBuilder sql = new StringBuilder("SELECT s.id FROM stations s WHERE 1=1");
        MapSqlParameterSource params = new MapSqlParameterSource();

        if (statuses != null && !statuses.isEmpty()) {
            List<String> statusNames = statuses.stream()
                    .map(StationStatus::name)
                    .toList();
            sql.append(" AND s.status::text IN (:statuses)");
            params.addValue("statuses", statusNames);
        }

        if (afterStationId != null) {
            sql.append(" AND s.id > :afterId");
            params.addValue("afterId", afterStationId);
        }

        sql.append(" ORDER BY s.id ASC LIMIT :limit");
        params.addValue("limit", batchSize);

        return jdbcTemplate.query(sql.toString(), params, UUID_MAPPER);
    }

    public List<StationSnapshotCoreRow> findStationCoresWithNoteByIds(List<UUID> stationIds) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        return jdbcTemplate.query(
                FIND_CORES_WITH_NOTE_SQL,
                new MapSqlParameterSource("stationIds", stationIds),
                SNAPSHOT_CORE_MAPPER
        );
    }

    public record StationSnapshotCoreRow(
            StationCoreRow core,
            String note
    ) {
    }
}

package com.evroute.routing.infrastructure.persistence;

import com.evroute.routing.application.usecase.SyncStationAvailabilityUseCase;
import com.evroute.routing.application.usecase.SyncStationProfileUseCase;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.projection.StationSyncState;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import com.evroute.routing.domain.port.out.StationReadModelSyncPort;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class StationReadModelSyncIntegrationTest {

    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);

    @Autowired
    private SyncStationProfileUseCase syncStationProfileUseCase;

    @Autowired
    private SyncStationAvailabilityUseCase syncStationAvailabilityUseCase;

    @Autowired
    private StationReadModelSyncPort stationReadModelSyncPort;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Test
    void syncProfile_shouldPreSnapCarAndMotorcycleNodesAndGuardDuplicateAndStaleEvents() {
        UUID stationId = UUID.randomUUID();
        UUID firstEventId = UUID.randomUUID();
        Instant t1 = Instant.parse("2026-12-14T03:00:00Z");

        StationProfileSyncPayload first = buildProfile(firstEventId, t1, stationId, "Trạm Hoàn Kiếm", HOAN_KIEM);

        assertThat(syncStationProfileUseCase.execute(first)).isEqualTo(StationSyncOutcome.APPLIED);
        assertThat(syncStationProfileUseCase.execute(first)).isEqualTo(StationSyncOutcome.SKIPPED_DUPLICATE);

        StationProfileSyncPayload stale = buildProfile(
                UUID.randomUUID(),
                t1.minusSeconds(30),
                stationId,
                "Tên cũ hơn",
                HOAN_KIEM
        );
        assertThat(syncStationProfileUseCase.execute(stale)).isEqualTo(StationSyncOutcome.SKIPPED_STALE);

        StationSyncState state = stationReadModelSyncPort.findSyncState(stationId).orElseThrow();
        assertThat(state.profileSynced()).isTrue();
        assertThat(state.carNodeId()).isNotNull().isPositive();
        assertThat(state.motorcycleNodeId()).isNotNull().isPositive();
        assertThat(state.carSnapDistanceMeters()).isLessThan(100.0);
        assertThat(state.snappedAt()).isNotNull();
    }

    @Test
    void syncAvailabilityBeforeProfile_shouldPreserveAvailabilityWhenProfileArrivesLater() {
        UUID stationId = UUID.randomUUID();
        Instant t1 = Instant.parse("2026-12-14T03:00:00Z");
        Instant t2 = Instant.parse("2026-12-14T03:01:00Z");

        StationAvailabilitySyncPayload availability = new StationAvailabilitySyncPayload(
                UUID.randomUUID(),
                t1,
                stationId,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                4,
                null,
                null,
                null,
                t1,
                "[]"
        );
        assertThat(syncStationAvailabilityUseCase.execute(availability)).isEqualTo(StationSyncOutcome.APPLIED);

        StationProfileSyncPayload profile = buildProfile(UUID.randomUUID(), t2, stationId, "Trạm đến sau", HOAN_KIEM);
        assertThat(syncStationProfileUseCase.execute(profile)).isEqualTo(StationSyncOutcome.APPLIED);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                """
                SELECT profile_synced, name, overall_availability_state,
                       total_operational_ports, total_available_ports, car_node_id
                FROM routing.station_read_model
                WHERE station_id = :stationId
                """,
                new MapSqlParameterSource("stationId", stationId)
        );

        assertThat(row.get("profile_synced")).isEqualTo(true);
        assertThat(row.get("name")).isEqualTo("Trạm đến sau");
        assertThat(row.get("overall_availability_state")).isEqualTo("AVAILABLE");
        assertThat(row.get("total_operational_ports")).isEqualTo(4);
        assertThat(row.get("total_available_ports")).isNull();
        assertThat(row.get("car_node_id")).isNotNull();
    }

    private static StationProfileSyncPayload buildProfile(
            UUID eventId,
            Instant occurredAt,
            UUID stationId,
            String name,
            GeoPoint location
    ) {
        return new StationProfileSyncPayload(
                eventId,
                occurredAt,
                stationId,
                name,
                "1 Đinh Tiên Hoàng, Hoàn Kiếm, Hà Nội",
                StationStatus.ACTIVE,
                "Asia/Ho_Chi_Minh",
                location,
                false,
                1,
                "Hoàn Kiếm",
                List.of("CAR_CHARGING"),
                List.of("CCS2"),
                List.of("DC"),
                new BigDecimal("120.00"),
                true,
                "[]",
                "[]",
                occurredAt
        );
    }
}

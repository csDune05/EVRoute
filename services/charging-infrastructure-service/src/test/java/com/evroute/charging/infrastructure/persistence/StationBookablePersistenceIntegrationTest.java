package com.evroute.charging.infrastructure.persistence;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.application.usecase.CreateStationUseCase;
import com.evroute.charging.application.usecase.UpdateStationUseCase;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.port.out.StationSearchPort;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class StationBookablePersistenceIntegrationTest {

    private static final Instant EVALUATION_TIME = Instant.parse("2026-12-18T03:00:00Z");

    @Autowired
    private CreateStationUseCase createStation;

    @Autowired
    private UpdateStationUseCase updateStation;

    @Autowired
    private StationSearchPort searchPort;

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    @Test
    void bookable_shouldPreserveOmittedUpdateAndFilterTrueFalseAndUnspecified() {
        UUID operatorId = UUID.randomUUID();
        String name = "R0 bookable " + UUID.randomUUID();
        jdbc.update("INSERT INTO public.operators (id, name) VALUES (:id, :name)",
                Map.of("id", operatorId, "name", name));
        var first = createStation.execute(new CreateStationCommand(spec(name, operatorId, true)));
        var second = createStation.execute(new CreateStationCommand(spec(name + " default", operatorId, null)));

        assertThat(second.summary().bookable()).isFalse();
        var unchanged = updateStation.execute(new UpdateStationCommand(
                first.summary().id(), spec(name, operatorId, null)));

        assertThat(unchanged.summary().bookable()).isTrue();
        assertThat(search(name, true)).containsExactly(first.summary().id());
        assertThat(search(name, false)).containsExactly(second.summary().id());
        assertThat(search(name, null)).containsExactlyInAnyOrder(first.summary().id(), second.summary().id());

        var disabled = updateStation.execute(new UpdateStationCommand(
                first.summary().id(), spec(name, operatorId, false)));

        assertThat(disabled.summary().bookable()).isFalse();
        assertThat(search(name, true)).isEmpty();
        assertThat(search(name, false)).containsExactlyInAnyOrder(first.summary().id(), second.summary().id());
    }

    private List<UUID> search(String name, Boolean bookable) {
        var criteria = StationFilterCriteria.builder().searchQuery(name).bookable(bookable).build();

        return searchPort.searchStations(criteria, StationSort.DEFAULT, 0, 20, EVALUATION_TIME)
                .items().stream().map(station -> station.id()).toList();
    }

    private StationWriteSpec spec(String name, UUID operatorId, Boolean bookable) {
        return new StationWriteSpec(name, "R0 isolated integration station", new GeoPoint(21.028511, 105.854165),
                null, null, "Asia/Ho_Chi_Minh", null, null, StationStatus.ACTIVE, bookable, null, null,
                List.of(), List.of(new StationServiceWriteSpec(operatorId, StationServiceType.MOTORBIKE_CHARGING,
                        StationServiceStatus.OPERATIONAL, List.of(), List.of(), List.of())));
    }
}

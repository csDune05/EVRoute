package com.evroute.routing.infrastructure.persistence;

import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.application.usecase.FindRouteToBestStationUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@SpringBootTest
@TestPropertySource(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class BestStationRoutingIntegrationTest {

    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);

    @Autowired
    private FindRouteToBestStationUseCase findRouteToBestStationUseCase;

    @Test
    void execute_shouldRankRealSyncedHanoiStationsWithOneToManyDijkstraAndGeometries() {
        FindBestStationRouteCommand command = new FindBestStationRouteCommand(
                HOAN_KIEM,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                5000,
                20,
                5,
                true,
                StationCandidateFilter.defaults(),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        BestStationRouteResult result = findRouteToBestStationUseCase.execute(command);

        assertThat(result.evaluatedCandidateCount()).isGreaterThan(0);
        assertThat(result.recommendations()).isNotEmpty().hasSizeLessThanOrEqualTo(5);

        RankedStationRoute best = result.recommendations().getFirst();
        assertThat(best.rank()).isEqualTo(1);
        assertThat(best.scoreBreakdown()).hasSize(5);
        assertThat(best.route().distanceMeters()).isPositive();
        assertThat(best.route().durationSeconds()).isPositive();
        assertThat(best.geometry()).isNotNull();
        assertThat(best.geometry().points().size()).isGreaterThanOrEqualTo(2);

        for (int i = 1; i < result.recommendations().size(); i++) {
            assertThat(result.recommendations().get(i - 1).totalScore())
                    .isGreaterThanOrEqualTo(result.recommendations().get(i).totalScore());
        }
    }

    @Test
    void execute_shouldFilterBatterySwapStationsForMotorcycleWithoutGeometry() {
        StationCandidateFilter swapFilter = new StationCandidateFilter(
                List.of(StationServiceType.BATTERY_SWAP),
                List.of(),
                List.of(),
                null,
                null,
                null,
                true,
                true,
                false,
                null,
                true,
                false
        );
        FindBestStationRouteCommand command = new FindBestStationRouteCommand(
                HOAN_KIEM,
                VehicleProfileCode.MOTORCYCLE,
                RouteObjective.SHORTEST,
                5000,
                15,
                3,
                false,
                swapFilter,
                RankingWeights.forPreset(RankingPriorityPreset.NEAREST)
        );

        BestStationRouteResult result = findRouteToBestStationUseCase.execute(command);

        assertThat(result.recommendations()).isNotEmpty();
        assertThat(result.recommendations()).allSatisfy(item -> {
            assertThat(item.evaluatedCandidate().candidate().serviceTypes()).contains(StationServiceType.BATTERY_SWAP);
            assertThat(item.geometry()).isNull();
        });
    }

    @Test
    void execute_shouldThrowNoSuitableStationFound_whenMinPowerUnreachable() {
        StationCandidateFilter impossibleFilter = new StationCandidateFilter(
                List.of(), List.of(), List.of(), new BigDecimal("9999"),
                null, null, true, true, false, null, true, false
        );
        FindBestStationRouteCommand command = new FindBestStationRouteCommand(
                HOAN_KIEM,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                5000,
                20,
                5,
                false,
                impossibleFilter,
                RankingWeights.forPreset(RankingPriorityPreset.HIGHEST_POWER)
        );

        assertThatThrownBy(() -> findRouteToBestStationUseCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.NO_SUITABLE_STATION_FOUND);
    }
}

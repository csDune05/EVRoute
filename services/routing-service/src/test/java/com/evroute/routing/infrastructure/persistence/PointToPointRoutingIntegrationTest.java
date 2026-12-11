package com.evroute.routing.infrastructure.persistence;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@SpringBootTest
@TestPropertySource(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class PointToPointRoutingIntegrationTest {

    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);
    private static final GeoPoint MY_DINH = new GeoPoint(21.020500, 105.764000);
    private static final GeoPoint OUT_OF_COVERAGE = new GeoPoint(35.6762, 139.6503);

    @Autowired
    private ComputePointToPointRouteUseCase computePointToPointRouteUseCase;

    @Test
    void execute_shouldComputeFastestCarRouteAcrossHanoiWithGeometry() {
        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                HOAN_KIEM,
                MY_DINH,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                false
        );

        PointToPointRoute route = computePointToPointRouteUseCase.execute(command);

        assertThat(route.originSnap().snapDistanceMeters()).isLessThan(100.0);
        assertThat(route.destinationSnap().snapDistanceMeters()).isLessThan(200.0);
        assertThat(route.summary().distanceMeters()).isBetween(9000.0, 15000.0);
        assertThat(route.summary().durationSeconds()).isBetween(500.0, 2000.0);
        assertThat(route.summary().edgeCount()).isGreaterThan(50);
        assertThat(route.geometry()).isNotNull();
        assertThat(route.geometry().points().size()).isGreaterThan(100);
        assertThat(route.steps()).isEmpty();
    }

    @Test
    void execute_shouldComputeRouteWithDetailedStepsAndMergedGeometry() {
        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                HOAN_KIEM,
                MY_DINH,
                VehicleProfileCode.MOTORCYCLE,
                RouteObjective.SHORTEST,
                true,
                true
        );

        PointToPointRoute route = computePointToPointRouteUseCase.execute(command);

        assertThat(route.summary().distanceMeters()).isBetween(8500.0, 15000.0);
        assertThat(route.steps()).hasSize(route.summary().edgeCount());
        assertThat(route.steps().getFirst().sequence()).isEqualTo(1);
        assertThat(route.steps().getLast().sequence()).isEqualTo(route.summary().edgeCount());
        assertThat(route.geometry()).isNotNull();
        assertThat(route.geometry().points().size()).isGreaterThan(100);
    }

    @Test
    void execute_shouldThrowRouteNotFound_whenOriginOutsideCoverage() {
        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                OUT_OF_COVERAGE,
                MY_DINH,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                false
        );

        assertThatThrownBy(() -> computePointToPointRouteUseCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.ROUTE_NOT_FOUND);
    }
}

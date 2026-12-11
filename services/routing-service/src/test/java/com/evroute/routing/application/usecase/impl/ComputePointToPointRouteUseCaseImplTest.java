package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComputePointToPointRouteUseCaseImplTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-11T10:30:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
    private static final VehicleProfile CAR_PROFILE = new VehicleProfile(
            (short) 1,
            VehicleProfileCode.CAR,
            "Ô tô",
            true
    );
    private static final GeoPoint ORIGIN = new GeoPoint(21.028511, 105.854165);
    private static final GeoPoint DESTINATION = new GeoPoint(21.020500, 105.764000);

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Mock
    private RoadGraphPort roadGraphPort;

    private ComputePointToPointRouteUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        RoutingGraphConfig config = new RoutingGraphConfig(2000.0, 0.015, 0.04);
        useCase = new ComputePointToPointRouteUseCaseImpl(
                vehicleProfileQueryPort,
                roadGraphPort,
                new RoutingBoundingBoxCalculator(),
                config,
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldReturnRouteFromInitialBoundingBoxWithoutFallback() {
        SnappedPoint originSnap = new SnappedPoint(ORIGIN, new GeoPoint(21.02850, 105.85387), 522868L, 30.4);
        SnappedPoint destSnap = new SnappedPoint(DESTINATION, new GeoPoint(21.02051, 105.76410), 105959L, 12.1);
        ComputedPath computedPath = new ComputedPath(
                new RouteSummary(10963.9, 808.5, 196),
                new GeoLineString(List.of(originSnap.snappedLocation(), destSnap.snappedLocation())),
                List.of()
        );

        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.of(originSnap));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0)).thenReturn(Optional.of(destSnap));
        when(roadGraphPort.findShortestPath(
                eq((short) 1),
                eq(522868L),
                eq(105959L),
                eq(RouteObjective.FASTEST),
                any(BoundingBox.class),
                eq(true),
                eq(false)
        )).thenReturn(Optional.of(computedPath));

        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                ORIGIN,
                DESTINATION,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                false
        );

        PointToPointRoute route = useCase.execute(command);

        assertThat(route.summary().distanceMeters()).isEqualTo(10963.9);
        assertThat(route.summary().durationSeconds()).isEqualTo(808.5);
        assertThat(route.generatedAt()).isEqualTo(FIXED_INSTANT);
        verify(roadGraphPort, times(1)).findShortestPath(
                eq((short) 1), eq(522868L), eq(105959L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        );
    }

    @Test
    void execute_shouldFallbackToExpandedBoundingBox_whenInitialBoxFindsNoPath() {
        SnappedPoint originSnap = new SnappedPoint(ORIGIN, new GeoPoint(21.02850, 105.85387), 522868L, 30.4);
        SnappedPoint destSnap = new SnappedPoint(DESTINATION, new GeoPoint(21.02051, 105.76410), 105959L, 12.1);
        ComputedPath computedPath = new ComputedPath(new RouteSummary(12400.0, 950.0, 210), null, List.of());

        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.of(originSnap));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0)).thenReturn(Optional.of(destSnap));
        when(roadGraphPort.findShortestPath(
                eq((short) 1),
                eq(522868L),
                eq(105959L),
                eq(RouteObjective.SHORTEST),
                any(BoundingBox.class),
                eq(false),
                eq(false)
        )).thenReturn(Optional.empty(), Optional.of(computedPath));

        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                ORIGIN,
                DESTINATION,
                VehicleProfileCode.CAR,
                RouteObjective.SHORTEST,
                false,
                false
        );

        PointToPointRoute route = useCase.execute(command);

        assertThat(route.summary().distanceMeters()).isEqualTo(12400.0);
        verify(roadGraphPort, times(2)).findShortestPath(
                eq((short) 1), eq(522868L), eq(105959L), eq(RouteObjective.SHORTEST),
                any(BoundingBox.class), eq(false), eq(false)
        );
    }

    @Test
    void execute_shouldShortCircuitZeroDistanceRoute_whenOriginAndDestinationSnapToSameNode() {
        SnappedPoint sameSnap = new SnappedPoint(ORIGIN, new GeoPoint(21.02850, 105.85387), 522868L, 10.0);
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.of(sameSnap));

        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                ORIGIN,
                ORIGIN,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                true
        );

        PointToPointRoute route = useCase.execute(command);

        assertThat(route.summary().distanceMeters()).isEqualTo(0.0);
        assertThat(route.summary().edgeCount()).isEqualTo(0);
        assertThat(route.geometry().points()).hasSize(2);
        verify(roadGraphPort, times(0)).findShortestPath(
                eq((short) 1), eq(522868L), eq(522868L), any(), any(), eq(true), eq(true)
        );
    }

    @Test
    void execute_shouldThrowRouteNotFound_whenOriginCannotSnap() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.empty());

        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                ORIGIN,
                DESTINATION,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                false
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.ROUTE_NOT_FOUND);
    }

    @Test
    void execute_shouldThrowRouteNotFound_whenVehicleProfileInactive() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.empty());

        ComputePointToPointRouteCommand command = new ComputePointToPointRouteCommand(
                ORIGIN,
                DESTINATION,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                true,
                false
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.ROUTE_NOT_FOUND);
        verifyNoInteractions(roadGraphPort);
    }
}

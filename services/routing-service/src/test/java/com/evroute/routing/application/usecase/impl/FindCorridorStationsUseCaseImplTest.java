package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.FindCorridorStationsCommand;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.CorridorStationsResult;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import com.evroute.routing.domain.service.StationReadModelEvaluator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FindCorridorStationsUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-16T08:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final GeoPoint ORIGIN = new GeoPoint(21.0285, 105.8542);
    private static final GeoPoint MID_A = new GeoPoint(21.0260, 105.8300);
    private static final GeoPoint MID_B = new GeoPoint(21.0220, 105.8000);
    private static final GeoPoint DESTINATION = new GeoPoint(21.0205, 105.7640);
    private static final VehicleProfile CAR = new VehicleProfile((short) 1, VehicleProfileCode.CAR, "Ô tô", true);

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Mock
    private RoadGraphPort roadGraphPort;

    @Mock
    private StationReadModelQueryPort stationReadModelQueryPort;

    private FindCorridorStationsUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        RoutingGraphConfig config = new RoutingGraphConfig(2000.0, 0.015, 0.04, Duration.ofMinutes(15));
        useCase = new FindCorridorStationsUseCaseImpl(
                vehicleProfileQueryPort,
                roadGraphPort,
                stationReadModelQueryPort,
                new StationReadModelEvaluator(),
                new RoutingBoundingBoxCalculator(),
                config,
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldRankCorridorStationsByDetourAscending_andRespectMaxDetour() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(ORIGIN, ORIGIN, 100L, 10.0)));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(DESTINATION, DESTINATION, 200L, 12.0)));

        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(10_000.0, 800.0, 150),
                new GeoLineString(List.of(ORIGIN, MID_A, DESTINATION)),
                List.of()
        )));

        StationReadCandidate highDetour = candidate("Trạm Lệch Nhiều", MID_A, 151L);
        StationReadCandidate lowDetour = candidate("Trạm Sát Tuyến", MID_B, 152L);
        StationReadCandidate tooFarDetour = candidate("Trạm Quá Xa", MID_A, 153L);

        when(stationReadModelQueryPort.findCandidatesAlongCorridor(
                any(GeoLineString.class), eq(VehicleProfileCode.CAR), eq(2000), any(), anyInt()
        )).thenReturn(List.of(highDetour, lowDetour, tooFarDetour));

        when(roadGraphPort.computeOneToManyCosts(
                eq((short) 1), eq(100L), eq(Set.of(151L, 152L, 153L)), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        )).thenReturn(Map.of(
                151L, new NodeRouteCost(151L, 5_000.0, 420.0, 60),
                152L, new NodeRouteCost(152L, 6_000.0, 460.0, 70),
                153L, new NodeRouteCost(153L, 8_000.0, 650.0, 90)
        ));

        when(roadGraphPort.computeManyToOneCosts(
                eq((short) 1), eq(Set.of(151L, 152L, 153L)), eq(200L), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        )).thenReturn(Map.of(
                151L, new NodeRouteCost(151L, 6_800.0, 530.0, 80), // total 11.8 km -> detour 1.8 km
                152L, new NodeRouteCost(152L, 4_400.0, 380.0, 55), // total 10.4 km -> detour 0.4 km
                153L, new NodeRouteCost(153L, 7_500.0, 620.0, 85)  // total 15.5 km -> detour 5.5 km (> maxDetour 3 km)
        ));

        FindCorridorStationsCommand command = new FindCorridorStationsCommand(
                ORIGIN, DESTINATION, VehicleProfileCode.CAR, RouteObjective.FASTEST,
                2000, 3000, 8, false, StationCandidateFilter.defaults()
        );

        CorridorStationsResult result = useCase.execute(command);

        assertThat(result.baseRouteGeometry()).isNull();
        assertThat(result.evaluatedCandidateCount()).isEqualTo(2);
        assertThat(result.stations()).hasSize(2);
        assertThat(result.stations().get(0).rank()).isEqualTo(1);
        assertThat(result.stations().get(0).evaluatedCandidate().candidate().name()).isEqualTo("Trạm Sát Tuyến");
        assertThat(result.stations().get(0).detourDistanceMeters()).isEqualTo(400.0);
        assertThat(result.stations().get(0).detourDurationSeconds()).isEqualTo(40.0);
        assertThat(result.stations().get(1).rank()).isEqualTo(2);
        assertThat(result.stations().get(1).evaluatedCandidate().candidate().name()).isEqualTo("Trạm Lệch Nhiều");
        assertThat(result.stations().get(1).detourDistanceMeters()).isEqualTo(1_800.0);
    }

    @Test
    void execute_shouldReturnEmptyList_whenNoEligibleCorridorStations() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(ORIGIN, ORIGIN, 100L, 10.0)));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(DESTINATION, DESTINATION, 200L, 12.0)));
        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(10_000.0, 800.0, 150),
                new GeoLineString(List.of(ORIGIN, DESTINATION)),
                List.of()
        )));
        when(stationReadModelQueryPort.findCandidatesAlongCorridor(
                any(GeoLineString.class), eq(VehicleProfileCode.CAR), eq(2000), any(), anyInt()
        )).thenReturn(List.of());

        FindCorridorStationsCommand command = new FindCorridorStationsCommand(
                ORIGIN, DESTINATION, VehicleProfileCode.CAR, RouteObjective.FASTEST,
                2000, null, 8, true, StationCandidateFilter.defaults()
        );

        CorridorStationsResult result = useCase.execute(command);

        assertThat(result.baseRouteGeometry()).isNotNull();
        assertThat(result.evaluatedCandidateCount()).isZero();
        assertThat(result.stations()).isEmpty();
    }

    private static StationReadCandidate candidate(String name, GeoPoint point, long nodeId) {
        return new StationReadCandidate(
                UUID.randomUUID(),
                name,
                "Hà Nội",
                point,
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(StationServiceType.CAR_CHARGING),
                List.of("CCS2"),
                List.of(),
                new BigDecimal("120.0"),
                false,
                List.of(),
                List.of(),
                nodeId,
                10.0,
                AvailabilityState.AVAILABLE,
                4,
                3,
                null,
                null,
                NOW
        );
    }
}

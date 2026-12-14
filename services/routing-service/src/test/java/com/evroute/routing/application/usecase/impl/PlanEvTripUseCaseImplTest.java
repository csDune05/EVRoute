package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.EvTripPlan;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.EnergyConsumptionEstimator;
import com.evroute.routing.domain.service.EvTripPlanner;
import com.evroute.routing.domain.service.MultiCriteriaStationScorer;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanEvTripUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-14T08:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final GeoPoint ORIGIN = new GeoPoint(21.0285, 105.8542);
    private static final GeoPoint MID_STATION = new GeoPoint(21.0245, 105.8250);
    private static final GeoPoint DESTINATION = new GeoPoint(21.0205, 105.7640);
    private static final VehicleProfile CAR = new VehicleProfile((short) 1, VehicleProfileCode.CAR, "Ô tô", true);

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Mock
    private RoadGraphPort roadGraphPort;

    @Mock
    private StationReadModelQueryPort stationReadModelQueryPort;

    private PlanEvTripUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        EnergyConsumptionEstimator energyEstimator = new EnergyConsumptionEstimator();
        EvTripPlanner evTripPlanner = new EvTripPlanner(energyEstimator, new MultiCriteriaStationScorer());
        RoutingGraphConfig config = new RoutingGraphConfig(2000.0, 0.015, 0.04, Duration.ofMinutes(15));
        useCase = new PlanEvTripUseCaseImpl(
                vehicleProfileQueryPort,
                roadGraphPort,
                stationReadModelQueryPort,
                new StationReadModelEvaluator(),
                energyEstimator,
                evTripPlanner,
                new RoutingBoundingBoxCalculator(),
                config,
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldReturnDirectSingleLeg_whenBatterySufficient() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(ORIGIN, ORIGIN, 100L, 15.0)));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(DESTINATION, DESTINATION, 200L, 15.0)));
        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(11_000.0, 810.0, 180),
                new GeoLineString(List.of(ORIGIN, DESTINATION)),
                List.of()
        )));

        PlanEvTripCommand command = new PlanEvTripCommand(
                ORIGIN, DESTINATION, VehicleProfileCode.CAR, RouteObjective.FASTEST,
                new VehicleEnergyProfile(60.0, 80.0, 15.0, 80.0, 16.5, 120.0),
                3000, 3, true, StationCandidateFilter.defaults(), RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        EvTripPlan plan = useCase.execute(command);

        assertThat(plan.chargingRequired()).isFalse();
        assertThat(plan.legs()).hasSize(1);
        assertThat(plan.chargingStops()).isEmpty();
        assertThat(plan.totalChargingSeconds()).isZero();
        verifyNoInteractions(stationReadModelQueryPort);
    }

    @Test
    void execute_shouldInsertChargingStopAndTwoLegs_whenBatteryInsufficientForDirectTrip() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(ORIGIN, ORIGIN, 100L, 15.0)));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(DESTINATION, DESTINATION, 200L, 15.0)));

        // Direct path: 11 km (needs 2.2 kWh = 22% on 10 kWh battery -> 25% - 22% = 3% < 15%)
        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(11_000.0, 810.0, 180),
                new GeoLineString(List.of(ORIGIN, MID_STATION, DESTINATION)),
                List.of()
        )));

        StationReadCandidate corridorStation = new StationReadCandidate(
                UUID.randomUUID(), "Trạm Sạc Cầu Giấy", "Cầu Giấy, Hà Nội", MID_STATION, StationStatus.ACTIVE,
                "Asia/Ho_Chi_Minh", List.of(StationServiceType.CAR_CHARGING), List.of("CCS2"), List.of(),
                new BigDecimal("120.0"), false, List.of(), List.of(),
                150L, 10.0, AvailabilityState.UNKNOWN, null, null, null, null, null
        );
        when(stationReadModelQueryPort.findCandidatesAlongCorridor(
                any(GeoLineString.class), eq(VehicleProfileCode.CAR), eq(3000), any(), anyInt()
        )).thenReturn(List.of(corridorStation));
        when(roadGraphPort.computeOneToManyCosts(
                eq((short) 1), eq(100L), eq(Set.of(150L)), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        )).thenReturn(Map.of(150L, new NodeRouteCost(150L, 3_500.0, 300.0, 40)));

        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(150L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), anyBoolean(), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(3_500.0, 300.0, 40),
                new GeoLineString(List.of(ORIGIN, MID_STATION)),
                List.of()
        )));
        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(150L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), anyBoolean(), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(8_000.0, 560.0, 120),
                new GeoLineString(List.of(MID_STATION, DESTINATION)),
                List.of()
        )));

        PlanEvTripCommand command = new PlanEvTripCommand(
                ORIGIN, DESTINATION, VehicleProfileCode.CAR, RouteObjective.FASTEST,
                new VehicleEnergyProfile(10.0, 25.0, 15.0, 80.0, 20.0, 120.0),
                3000, 2, true, StationCandidateFilter.defaults(), RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        EvTripPlan plan = useCase.execute(command);

        assertThat(plan.chargingRequired()).isTrue();
        assertThat(plan.legs()).hasSize(2);
        assertThat(plan.chargingStops()).hasSize(1);
        assertThat(plan.chargingStops().getFirst().station().candidate().name()).isEqualTo("Trạm Sạc Cầu Giấy");
        assertThat(plan.totalChargingSeconds()).isPositive();
        assertThat(plan.estimatedFinalArrivalSocPercent()).isGreaterThanOrEqualTo(15.0);
    }

    @Test
    void execute_shouldThrowUnreachableWithBattery_whenNoCorridorStationsFound() {
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(ORIGIN, ORIGIN, 100L, 15.0)));
        when(roadGraphPort.snapToMainComponent(DESTINATION, (short) 1, 2000.0))
                .thenReturn(Optional.of(new SnappedPoint(DESTINATION, DESTINATION, 200L, 15.0)));
        when(roadGraphPort.findShortestPath(
                eq((short) 1), eq(100L), eq(200L), eq(RouteObjective.FASTEST),
                any(BoundingBox.class), eq(true), eq(false)
        )).thenReturn(Optional.of(new ComputedPath(
                new RouteSummary(11_000.0, 810.0, 180),
                new GeoLineString(List.of(ORIGIN, DESTINATION)),
                List.of()
        )));
        when(stationReadModelQueryPort.findCandidatesAlongCorridor(
                any(GeoLineString.class), eq(VehicleProfileCode.CAR), eq(3000), any(), anyInt()
        )).thenReturn(List.of());

        PlanEvTripCommand command = new PlanEvTripCommand(
                ORIGIN, DESTINATION, VehicleProfileCode.CAR, RouteObjective.FASTEST,
                new VehicleEnergyProfile(10.0, 25.0, 15.0, 80.0, 20.0, 120.0),
                3000, 2, false, StationCandidateFilter.defaults(), RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.UNREACHABLE_WITH_BATTERY);
    }
}

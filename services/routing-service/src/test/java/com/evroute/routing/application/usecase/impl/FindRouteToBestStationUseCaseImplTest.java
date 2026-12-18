package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.PriceRule;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.StationReadModelQueryPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FindRouteToBestStationUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-12-14T07:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final GeoPoint ORIGIN = new GeoPoint(21.028511, 105.854165);
    private static final VehicleProfile CAR_PROFILE = new VehicleProfile(
            (short) 1, VehicleProfileCode.CAR, "Ô tô", true
    );

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Mock
    private RoadGraphPort roadGraphPort;

    @Mock
    private StationReadModelQueryPort stationReadModelQueryPort;

    private FindRouteToBestStationUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        RoutingGraphConfig config = new RoutingGraphConfig(2000.0, 0.015, 0.04, Duration.ofMinutes(15));
        useCase = new FindRouteToBestStationUseCaseImpl(
                vehicleProfileQueryPort,
                roadGraphPort,
                stationReadModelQueryPort,
                new StationReadModelEvaluator(),
                new MultiCriteriaStationScorer(),
                new RoutingBoundingBoxCalculator(),
                config,
                FIXED_CLOCK
        );
    }

    @Test
    void execute_shouldRunOneToManyCostAndFetchGeometriesOnlyForTopLimit() {
        SnappedPoint originSnap = new SnappedPoint(ORIGIN, ORIGIN, 522868L, 20.0);
        StationReadCandidate stationA = buildCandidate("Trạm A", 1001L, "3500", "150", 4);
        StationReadCandidate stationB = buildCandidate("Trạm B", 1002L, "4500", "60", 1);

        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.of(originSnap));
        when(stationReadModelQueryPort.findCandidatesWithinRadius(
                eq(ORIGIN), eq(VehicleProfileCode.CAR), eq(10000), any(), anyInt()
        )).thenReturn(List.of(stationA, stationB));
        when(roadGraphPort.computeOneToManyCosts(
                eq((short) 1), eq(522868L), eq(Set.of(1001L, 1002L)), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        )).thenReturn(Map.of(
                1001L, new NodeRouteCost(1001L, 1200.0, 140.0, 12),
                1002L, new NodeRouteCost(1002L, 2500.0, 290.0, 24)
        ));
        when(roadGraphPort.computeOneToManyGeometries(
                eq((short) 1), eq(522868L), eq(Set.of(1001L)), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        )).thenReturn(Map.of(
                1001L, new GeoLineString(List.of(ORIGIN, stationA.location()))
        ));

        FindBestStationRouteCommand command = new FindBestStationRouteCommand(
                ORIGIN,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                10000,
                30,
                1,
                true,
                StationCandidateFilter.defaults(),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        BestStationRouteResult result = useCase.execute(command);

        assertThat(result.evaluatedCandidateCount()).isEqualTo(2);
        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.recommendations().getFirst().evaluatedCandidate().candidate().name()).isEqualTo("Trạm A");
        assertThat(result.recommendations().getFirst().geometry()).isNotNull();
        verify(roadGraphPort).computeOneToManyGeometries(
                eq((short) 1), eq(522868L), eq(Set.of(1001L)), eq(RouteObjective.FASTEST), any(BoundingBox.class)
        );
    }

    @Test
    void execute_shouldThrowNoSuitableStationFound_whenNoCandidatesExist() {
        SnappedPoint originSnap = new SnappedPoint(ORIGIN, ORIGIN, 522868L, 20.0);
        when(vehicleProfileQueryPort.findActiveByCode(VehicleProfileCode.CAR)).thenReturn(Optional.of(CAR_PROFILE));
        when(roadGraphPort.snapToMainComponent(ORIGIN, (short) 1, 2000.0)).thenReturn(Optional.of(originSnap));
        when(stationReadModelQueryPort.findCandidatesWithinRadius(
                eq(ORIGIN), eq(VehicleProfileCode.CAR), eq(5000), any(), anyInt()
        )).thenReturn(List.of());

        FindBestStationRouteCommand command = new FindBestStationRouteCommand(
                ORIGIN,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                5000,
                20,
                5,
                false,
                StationCandidateFilter.defaults(),
                RankingWeights.forPreset(RankingPriorityPreset.NEAREST)
        );

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.NO_SUITABLE_STATION_FOUND);
        verify(roadGraphPort, never()).computeOneToManyGeometries(any(Short.class), any(Long.class), any(), any(), any());
    }

    private static StationReadCandidate buildCandidate(
            String name,
            long nodeId,
            String priceAmount,
            String powerKw,
            int availablePorts
    ) {
        return new StationReadCandidate(
                UUID.randomUUID(),
                name,
                "Hà Nội",
                new GeoPoint(21.03, 105.85),
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(),
                List.of("CCS2"),
                List.of(),
                new BigDecimal(powerKw),
                false,
                List.of(),
                List.of(new PriceRule(ServicePriceType.PER_KWH, new BigDecimal(priceAmount), "VND", null, null)),
                nodeId,
                15.0,
                AvailabilityState.AVAILABLE,
                availablePorts,
                availablePorts,
                null,
                null,
                NOW.minusSeconds(60)
        );
    }
}

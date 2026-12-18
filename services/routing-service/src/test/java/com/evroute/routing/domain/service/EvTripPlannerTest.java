package com.evroute.routing.domain.service;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EvTripPlannerTest {

    private final EnergyConsumptionEstimator estimator = new EnergyConsumptionEstimator();
    private final EvTripPlanner planner = new EvTripPlanner(estimator, new MultiCriteriaStationScorer());

    @Test
    void selectBestChargingStop_shouldFilterUnreachableAndPreferOnRouteFastCharger() {
        VehicleEnergyProfile energy = new VehicleEnergyProfile(20.0, 30.0, 15.0, 80.0, 20.0, 120.0);
        // Usable energy before 15% reserve = 3 kWh -> 15 km max reach
        GeoPoint destination = new GeoPoint(21.0205, 105.7640);

        EvaluatedStationCandidate reachableFast = buildCandidate(
                "Trạm Dọc Đường 150kW", new GeoPoint(21.0250, 105.8100), 6000.0, 500.0, "150"
        );
        EvaluatedStationCandidate unreachableFar = buildCandidate(
                "Trạm Quá Xa", new GeoPoint(21.0210, 105.7700), 18000.0, 1400.0, "250"
        );

        Optional<EvTripPlanner.SelectedStopOption> selected = planner.selectBestChargingStop(
                List.of(reachableFast, unreachableFar),
                30.0,
                destination,
                11000.0,
                energy,
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        assertThat(selected).isPresent();
        assertThat(selected.get().station().candidate().name()).isEqualTo("Trạm Dọc Đường 150kW");
        assertThat(selected.get().arrivalSocPercent()).isGreaterThanOrEqualTo(15.0);
        assertThat(selected.get().targetSocPercent()).isEqualTo(80.0);
        assertThat(selected.get().scoreBreakdown()).hasSize(5);
    }

    @Test
    void selectBestChargingStop_shouldReturnEmpty_whenAllStationsExceedBatteryRange() {
        VehicleEnergyProfile energy = new VehicleEnergyProfile(10.0, 16.0, 15.0, 80.0, 20.0, 60.0);
        // Usable before 15% = 0.1 kWh -> 500 m
        EvaluatedStationCandidate tooFar = buildCandidate(
                "Trạm 3km", new GeoPoint(21.0250, 105.8200), 3000.0, 300.0, "60"
        );

        Optional<EvTripPlanner.SelectedStopOption> selected = planner.selectBestChargingStop(
                List.of(tooFar),
                16.0,
                new GeoPoint(21.0205, 105.7640),
                11000.0,
                energy,
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        assertThat(selected).isEmpty();
    }

    private static EvaluatedStationCandidate buildCandidate(
            String name,
            GeoPoint location,
            double legDistanceMeters,
            double legDurationSeconds,
            String powerKw
    ) {
        StationReadCandidate raw = new StationReadCandidate(
                UUID.randomUUID(),
                name,
                "Hà Nội",
                location,
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(StationServiceType.CAR_CHARGING),
                List.of("CCS2"),
                List.of(),
                new BigDecimal(powerKw),
                false,
                List.of(),
                List.of(),
                999L,
                15.0,
                AvailabilityState.UNKNOWN,
                null, null, null, null, null
        );

        return new EvaluatedStationCandidate(
                raw,
                OpeningStatus.UNKNOWN,
                null,
                AvailabilityState.UNKNOWN,
                AvailabilityFreshness.UNKNOWN,
                new RouteSummary(legDistanceMeters, legDurationSeconds, 10)
        );
    }
}

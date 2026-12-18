package com.evroute.routing.infrastructure.persistence;

import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.application.usecase.PlanEvTripUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.EvTripPlan;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
@SpringBootTest
@TestPropertySource(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class EvTripPlanIntegrationTest {

    private static final GeoPoint HOAN_KIEM = new GeoPoint(21.028511, 105.854165);
    private static final GeoPoint MY_DINH = new GeoPoint(21.020500, 105.764000);

    @Autowired
    private PlanEvTripUseCase planEvTripUseCase;

    @Test
    void execute_shouldReturnDirectTripWithoutCharging_whenBatteryHigh() {
        PlanEvTripCommand command = new PlanEvTripCommand(
                HOAN_KIEM,
                MY_DINH,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new VehicleEnergyProfile(59.6, 80.0, 15.0, 80.0, 16.5, 120.0),
                3000,
                3,
                true,
                StationCandidateFilter.defaults(),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        EvTripPlan plan = planEvTripUseCase.execute(command);

        assertThat(plan.chargingRequired()).isFalse();
        assertThat(plan.legs()).hasSize(1);
        assertThat(plan.chargingStops()).isEmpty();
        assertThat(plan.estimatedFinalArrivalSocPercent()).isGreaterThan(70.0);
        assertThat(plan.legs().getFirst().geometry()).isNotNull();
    }

    @Test
    void execute_shouldInsertRealChargingStopAlongHanoiCorridor_whenBatteryLow() {
        StationCandidateFilter carFilter = new StationCandidateFilter(
                List.of(StationServiceType.CAR_CHARGING),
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
        // 10 kWh battery @ 25% SoC, 15% reserve, 20 kWh/100km -> usable 5 km before reserve;
        // direct ~11 km requires 2.2 kWh (22%) -> MUST charge once along Hoan Kiem -> My Dinh corridor!
        PlanEvTripCommand command = new PlanEvTripCommand(
                HOAN_KIEM,
                MY_DINH,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new VehicleEnergyProfile(10.0, 25.0, 15.0, 80.0, 20.0, 120.0),
                3000,
                2,
                true,
                carFilter,
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        EvTripPlan plan = planEvTripUseCase.execute(command);

        assertThat(plan.chargingRequired()).isTrue();
        assertThat(plan.chargingStops()).hasSize(1);
        assertThat(plan.legs()).hasSize(2);
        assertThat(plan.totalChargingSeconds()).isPositive();
        assertThat(plan.estimatedFinalArrivalSocPercent()).isGreaterThanOrEqualTo(15.0);
        assertThat(plan.legs().getFirst().geometry()).isNotNull();
        assertThat(plan.legs().get(1).geometry()).isNotNull();
    }

    @Test
    void execute_shouldThrowUnreachableWithBattery_whenRangeTooSmallForAnyStation() {
        PlanEvTripCommand command = new PlanEvTripCommand(
                HOAN_KIEM,
                MY_DINH,
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new VehicleEnergyProfile(2.0, 15.1, 15.0, 80.0, 50.0, 60.0),
                3000,
                2,
                false,
                StationCandidateFilter.defaults(),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED)
        );

        assertThatThrownBy(() -> planEvTripUseCase.execute(command))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(RouteErrorCode.UNREACHABLE_WITH_BATTERY);
    }
}

package com.evroute.routing.domain.service;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.model.valueobject.ChargingEstimate;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class EnergyConsumptionEstimatorTest {

    private final EnergyConsumptionEstimator estimator = new EnergyConsumptionEstimator();

    @Test
    void estimateEnergyAndSocDrop_shouldMatchLinearConsumptionModel() {
        VehicleEnergyProfile profile = new VehicleEnergyProfile(60.0, 50.0, 15.0, 80.0, 15.0, 120.0);

        double energyKwh = estimator.estimateEnergyKwh(20_000.0, profile);
        double arrivalSoc = estimator.socPercentAfterDistance(50.0, 20_000.0, profile);
        double maxReach = estimator.maxReachableDistanceMeters(50.0, 15.0, profile);

        assertThat(energyKwh).isCloseTo(3.0, within(1e-6));
        assertThat(arrivalSoc).isCloseTo(45.0, within(1e-6));
        assertThat(maxReach).isCloseTo(140_000.0, within(1e-3));
    }

    @Test
    void estimateChargingSession_shouldCapByVehicleMaxPowerAndSupportSwapDuration() {
        VehicleEnergyProfile profile = new VehicleEnergyProfile(60.0, 20.0, 15.0, 80.0, 16.0, 100.0);

        ChargingEstimate dcFast = estimator.estimateChargingSession(
                20.0, 80.0, new BigDecimal("250.0"), false, profile
        );
        ChargingEstimate fallbackPower = estimator.estimateChargingSession(
                20.0, 80.0, null, false, profile
        );
        ChargingEstimate swap = estimator.estimateChargingSession(
                20.0, 80.0, null, true, profile
        );

        assertThat(dcFast.energyAddedKwh()).isCloseTo(36.0, within(1e-6));
        assertThat(dcFast.effectiveChargePowerKw()).isCloseTo(100.0, within(1e-6));
        assertThat(dcFast.estimatedChargingSeconds()).isCloseTo((36.0 / 100.0) * 3600.0 / 0.85, within(1e-3));

        assertThat(fallbackPower.effectiveChargePowerKw()).isCloseTo(30.0, within(1e-6));
        assertThat(swap.estimatedChargingSeconds()).isCloseTo(300.0, within(1e-6));
    }

    @Test
    void vehicleEnergyProfile_shouldRejectTargetSocNotGreaterThanMinArrivalSoc() {
        assertThatThrownBy(() -> new VehicleEnergyProfile(60.0, 30.0, 50.0, 50.0, 16.0, 120.0))
                .isInstanceOf(DomainException.class);
    }
}

package com.evroute.routing.domain.service;

import com.evroute.routing.domain.model.valueobject.ChargingEstimate;
import com.evroute.routing.domain.model.valueobject.VehicleEnergyProfile;

import java.math.BigDecimal;

public class EnergyConsumptionEstimator {

    private static final double METERS_PER_100_KM = 100_000.0;
    private static final double DEFAULT_FALLBACK_CHARGE_POWER_KW = 30.0;
    private static final double CHARGING_EFFICIENCY = 0.85;
    private static final double BATTERY_SWAP_DURATION_SECONDS = 300.0;
    private static final double MIN_SAFE_EMERGENCY_SOC = 2.0;

    public double estimateEnergyKwh(double distanceMeters, VehicleEnergyProfile profile) {
        if (distanceMeters <= 0.0) {
            return 0.0;
        }

        return (distanceMeters / METERS_PER_100_KM) * profile.consumptionKwhPer100Km();
    }

    public double socPercentAfterDistance(
            double departureSocPercent,
            double distanceMeters,
            VehicleEnergyProfile profile
    ) {
        return Math.max(0.0, rawSocPercentAfterDistance(departureSocPercent, distanceMeters, profile));
    }

    public double rawSocPercentAfterDistance(
            double departureSocPercent,
            double distanceMeters,
            VehicleEnergyProfile profile
    ) {
        double energyKwh = estimateEnergyKwh(distanceMeters, profile);
        double socDrop = (energyKwh / profile.batteryCapacityKwh()) * 100.0;

        return departureSocPercent - socDrop;
    }

    public double resolveStopReserveSocPercent(double currentSocPercent, VehicleEnergyProfile profile) {
        if (currentSocPercent > profile.minArrivalSocPercent()) {
            return profile.minArrivalSocPercent();
        }

        return Math.max(MIN_SAFE_EMERGENCY_SOC, currentSocPercent - 0.5);
    }

    public double maxReachableDistanceMeters(
            double currentSocPercent,
            double reserveSocPercent,
            VehicleEnergyProfile profile
    ) {
        double usableSoc = Math.max(0.0, currentSocPercent - reserveSocPercent);
        double usableKwh = profile.batteryCapacityKwh() * (usableSoc / 100.0);

        return (usableKwh / profile.consumptionKwhPer100Km()) * METERS_PER_100_KM;
    }

    public ChargingEstimate estimateChargingSession(
            double arrivalSocPercent,
            double targetSocPercent,
            BigDecimal stationMaxPowerKw,
            boolean batterySwapOnly,
            VehicleEnergyProfile profile
    ) {
        double effectiveTargetSoc = Math.max(arrivalSocPercent, targetSocPercent);
        double energyAddedKwh = profile.batteryCapacityKwh() * ((effectiveTargetSoc - arrivalSocPercent) / 100.0);
        double effectivePowerKw = resolveEffectiveChargePowerKw(stationMaxPowerKw, profile);

        if (energyAddedKwh <= 0.0) {
            return new ChargingEstimate(0.0, effectivePowerKw, 0.0);
        }
        if (batterySwapOnly) {
            return new ChargingEstimate(energyAddedKwh, effectivePowerKw, BATTERY_SWAP_DURATION_SECONDS);
        }

        double chargingSeconds = (energyAddedKwh / effectivePowerKw) * 3600.0 / CHARGING_EFFICIENCY;

        return new ChargingEstimate(energyAddedKwh, effectivePowerKw, chargingSeconds);
    }

    private static double resolveEffectiveChargePowerKw(
            BigDecimal stationMaxPowerKw,
            VehicleEnergyProfile profile
    ) {
        double stationPower = stationMaxPowerKw != null && stationMaxPowerKw.doubleValue() > 0.0
                ? stationMaxPowerKw.doubleValue()
                : DEFAULT_FALLBACK_CHARGE_POWER_KW;

        if (profile.maxVehicleChargePowerKw() != null) {
            return Math.min(stationPower, profile.maxVehicleChargePowerKw());
        }

        return stationPower;
    }
}

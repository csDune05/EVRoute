package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;

public record VehicleEnergyProfile(
        double batteryCapacityKwh,
        double currentSocPercent,
        double minArrivalSocPercent,
        double targetChargeSocPercent,
        double consumptionKwhPer100Km,
        Double maxVehicleChargePowerKw
) {

    public static final double DEFAULT_MIN_ARRIVAL_SOC = 15.0;
    public static final double DEFAULT_TARGET_CHARGE_SOC = 80.0;

    public VehicleEnergyProfile {
        if (!Double.isFinite(batteryCapacityKwh) || batteryCapacityKwh <= 0.0 || batteryCapacityKwh > 250.0) {
            throw DomainException.invalidField("vehicleEnergy.batteryCapacityKwh", "phải nằm trong (0, 250]");
        }
        if (!Double.isFinite(currentSocPercent) || currentSocPercent < 1.0 || currentSocPercent > 100.0) {
            throw DomainException.invalidField("vehicleEnergy.currentSocPercent", "phải nằm trong [1, 100]");
        }
        if (!Double.isFinite(minArrivalSocPercent) || minArrivalSocPercent < 5.0 || minArrivalSocPercent > 80.0) {
            throw DomainException.invalidField("vehicleEnergy.minArrivalSocPercent", "phải nằm trong [5, 80]");
        }
        if (!Double.isFinite(targetChargeSocPercent) || targetChargeSocPercent < 20.0
                || targetChargeSocPercent > 100.0) {
            throw DomainException.invalidField("vehicleEnergy.targetChargeSocPercent", "phải nằm trong [20, 100]");
        }
        if (targetChargeSocPercent <= minArrivalSocPercent) {
            throw DomainException.invalidField(
                    "vehicleEnergy.targetChargeSocPercent",
                    "phải lớn hơn minArrivalSocPercent"
            );
        }
        if (!Double.isFinite(consumptionKwhPer100Km) || consumptionKwhPer100Km <= 0.0
                || consumptionKwhPer100Km > 100.0) {
            throw DomainException.invalidField("vehicleEnergy.consumptionKwhPer100Km", "phải nằm trong (0, 100]");
        }
        if (maxVehicleChargePowerKw != null
                && (!Double.isFinite(maxVehicleChargePowerKw) || maxVehicleChargePowerKw <= 0.0)) {
            throw DomainException.invalidField("vehicleEnergy.maxVehicleChargePowerKw", "phải lớn hơn 0");
        }
    }
}

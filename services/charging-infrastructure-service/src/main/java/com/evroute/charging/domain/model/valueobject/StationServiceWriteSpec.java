package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record StationServiceWriteSpec(
        UUID operatorId,
        StationServiceType serviceType,
        StationServiceStatus status,
        List<ChargingCapabilityWriteSpec> chargingCapabilities,
        List<SwapCapabilityWriteSpec> swapCapabilities,
        List<ServicePriceWriteSpec> prices
) {

    public StationServiceWriteSpec {
        status = status == null ? StationServiceStatus.OPERATIONAL : status;
        chargingCapabilities = chargingCapabilities == null ? List.of() : List.copyOf(chargingCapabilities);
        swapCapabilities = swapCapabilities == null ? List.of() : List.copyOf(swapCapabilities);
        prices = prices == null ? List.of() : List.copyOf(prices);

        List<FieldViolation> violations = new ArrayList<>();

        if (operatorId == null) {
            violations.add(new FieldViolation("operatorId", "không được để trống"));
        }
        if (serviceType == null) {
            violations.add(new FieldViolation("serviceType", "không được để trống"));
        } else if (serviceType == StationServiceType.BATTERY_SWAP && !chargingCapabilities.isEmpty()) {
            violations.add(new FieldViolation(
                    "chargingCapabilities",
                    "dịch vụ BATTERY_SWAP không được khai báo chargingCapabilities"
            ));
        } else if (serviceType != StationServiceType.BATTERY_SWAP && !swapCapabilities.isEmpty()) {
            violations.add(new FieldViolation(
                    "swapCapabilities",
                    "dịch vụ sạc điện không được khai báo swapCapabilities"
            ));
        }

        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }
}

package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.enums.ChargingCurrentType;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationServiceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

public record StationCandidateFilter(
        List<StationServiceType> serviceTypes,
        List<String> connectorTypeCodes,
        List<ChargingCurrentType> currentTypes,
        BigDecimal minPowerKw,
        ServicePriceType priceType,
        BigDecimal maxPriceAmount,
        boolean openNow,
        boolean includeUnknownOpeningHours,
        boolean requireKnownAvailability,
        Integer minAvailablePorts,
        boolean excludeLowConfidenceCoordinates,
        boolean bookableOnly
) {

    public StationCandidateFilter {
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
        connectorTypeCodes = normalizeCodes(connectorTypeCodes);
        currentTypes = currentTypes == null ? List.of() : List.copyOf(currentTypes);

        if (minPowerKw != null && minPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("filters.minPowerKw", "phải lớn hơn 0");
        }
        if (maxPriceAmount != null && maxPriceAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw DomainException.invalidField("filters.maxPriceAmount", "không được âm");
        }
        if (maxPriceAmount != null && priceType == null) {
            throw DomainException.invalidField("filters.priceType", "bắt buộc đi kèm khi lọc theo maxPriceAmount");
        }
        if (minAvailablePorts != null && minAvailablePorts < 1) {
            throw DomainException.invalidField("filters.minAvailablePorts", "phải lớn hơn hoặc bằng 1");
        }
    }

    public static StationCandidateFilter defaults() {
        return new StationCandidateFilter(
                List.of(),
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
    }

    private static List<String> normalizeCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }

        return codes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(c -> c.trim().toUpperCase(Locale.ROOT))
                .distinct()
                .toList();
    }
}

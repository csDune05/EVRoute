package com.evroute.charging.domain.model.projection;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record StationSummary(
        UUID id,
        String name,
        String address,
        GeoPoint location,
        AdministrativeAreaSummary administrativeArea,
        String timezone,
        StationStatus status,
        boolean bookable,
        List<StationServiceType> serviceTypes,
        List<OperatorSummary> operators,
        List<ConnectorTypeSummary> connectorTypes,
        BigDecimal maximumPowerKw,
        OpeningStatus openingStatus,
        List<PriceSummary> referencePrices,
        String phoneNumber,
        String imageUrl,
        Instant lastVerifiedAt,
        Instant updatedAt
) {

    public StationSummary {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(address, "address must not be null");
        Objects.requireNonNull(timezone, "timezone must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(openingStatus, "openingStatus must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        serviceTypes = serviceTypes == null ? List.of() : List.copyOf(serviceTypes);
        operators = operators == null ? List.of() : List.copyOf(operators);
        connectorTypes = connectorTypes == null ? List.of() : List.copyOf(connectorTypes);
        referencePrices = referencePrices == null ? List.of() : List.copyOf(referencePrices);
    }
}

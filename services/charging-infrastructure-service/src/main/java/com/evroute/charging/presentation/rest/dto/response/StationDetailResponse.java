package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StationDetailResponse(
        UUID id,
        String name,
        String address,
        GeoPointResponse location,
        AdministrativeAreaSummaryResponse administrativeArea,
        String timezone,
        StationStatus status,
        boolean bookable,
        List<StationServiceType> serviceTypes,
        List<OperatorSummaryResponse> operators,
        List<ConnectorTypeSummaryResponse> connectorTypes,
        BigDecimal maximumPowerKw,
        OpeningStatus openingStatus,
        List<PriceSummaryResponse> referencePrices,
        String phoneNumber,
        String imageUrl,
        Instant lastVerifiedAt,
        Instant updatedAt,
        boolean openingHoursKnown,
        List<DailyOpeningHoursResponse> openingHours,
        List<StationServiceResponse> services,
        Instant createdAt
) {
}

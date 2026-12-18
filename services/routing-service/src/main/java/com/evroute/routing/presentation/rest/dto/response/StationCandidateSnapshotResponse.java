package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.ChargingCurrentType;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationServiceType;
import com.evroute.routing.domain.enums.StationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Thông tin tóm tắt của trạm ứng viên kèm trạng thái đánh giá tại thời điểm gọi")
public record StationCandidateSnapshotResponse(
        UUID stationId,
        String name,
        String address,
        GeoPointResponse location,
        StationStatus status,
        boolean bookable,
        List<StationServiceType> serviceTypes,
        List<String> connectorTypeCodes,
        List<ChargingCurrentType> currentTypes,
        Double maximumPowerKw,
        OpeningStatus openingStatus,
        ServicePriceType effectivePriceType,
        Double effectivePriceAmount,
        String effectivePriceCurrency,
        AvailabilityState availabilityState,
        AvailabilityFreshness availabilityFreshness,
        Integer totalAvailablePorts,
        Integer totalReadyBatteries,
        Instant availabilityObservedAt
) {
}

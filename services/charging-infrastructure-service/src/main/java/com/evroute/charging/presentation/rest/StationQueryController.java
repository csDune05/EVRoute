package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.application.usecase.FindNearbyStationsUseCase;
import com.evroute.charging.application.usecase.GetStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.GetStationDetailUseCase;
import com.evroute.charging.application.usecase.GetStationMapPinsUseCase;
import com.evroute.charging.application.usecase.SearchStationsUseCase;
import com.evroute.charging.presentation.rest.dto.NearbyStationResponse;
import com.evroute.charging.presentation.rest.dto.StationAvailabilityResponse;
import com.evroute.charging.presentation.rest.dto.StationDetailResponse;
import com.evroute.charging.presentation.rest.dto.StationMapPinResponse;
import com.evroute.charging.presentation.rest.dto.StationSearchResponse;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser.RawStationFilterParams;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stations")
@RequiredArgsConstructor
public class StationQueryController {

    private final SearchStationsUseCase searchStationsUseCase;
    private final GetStationMapPinsUseCase getStationMapPinsUseCase;
    private final FindNearbyStationsUseCase findNearbyStationsUseCase;
    private final GetStationDetailUseCase getStationDetailUseCase;
    private final GetStationAvailabilityUseCase getStationAvailabilityUseCase;
    private final StationFilterParamParser filterParamParser;
    private final StationRestMapper stationRestMapper;

    @GetMapping
    public StationSearchResponse searchStations(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String bbox,
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @RequestParam(required = false) List<String> operatorIds,
            @RequestParam(required = false) List<String> serviceTypes,
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @RequestParam(required = false) List<String> currentTypes,
            @RequestParam(required = false) String minPowerKw,
            @RequestParam(required = false) String maxPowerKw,
            @RequestParam(required = false) String priceType,
            @RequestParam(required = false) String maxPriceAmount,
            @RequestParam(required = false) String hasPrice,
            @RequestParam(required = false) String openNow,
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                q, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, statuses
        );
        SearchStationsQuery query = filterParamParser.parseSearchStationsQuery(raw, sort, page, size);
        return stationRestMapper.toStationSearchResponse(searchStationsUseCase.execute(query));
    }

    @GetMapping("/map-pins")
    public StationMapPinResponse getStationMapPins(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String bbox,
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @RequestParam(required = false) List<String> operatorIds,
            @RequestParam(required = false) List<String> serviceTypes,
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @RequestParam(required = false) List<String> currentTypes,
            @RequestParam(required = false) String minPowerKw,
            @RequestParam(required = false) String maxPowerKw,
            @RequestParam(required = false) String priceType,
            @RequestParam(required = false) String maxPriceAmount,
            @RequestParam(required = false) String hasPrice,
            @RequestParam(required = false) String openNow,
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) String limit
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                q, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, statuses
        );
        GetStationMapPinsQuery query = filterParamParser.parseMapPinsQuery(raw, limit);
        return stationRestMapper.toStationMapPinResponse(getStationMapPinsUseCase.execute(query));
    }

    @GetMapping("/nearby")
    public NearbyStationResponse findNearbyStations(
            @RequestParam(required = false) String latitude,
            @RequestParam(required = false) String longitude,
            @RequestParam(required = false) String radiusMeters,
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @RequestParam(required = false) List<String> operatorIds,
            @RequestParam(required = false) List<String> serviceTypes,
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @RequestParam(required = false) List<String> currentTypes,
            @RequestParam(required = false) String minPowerKw,
            @RequestParam(required = false) String maxPowerKw,
            @RequestParam(required = false) String priceType,
            @RequestParam(required = false) String maxPriceAmount,
            @RequestParam(required = false) String hasPrice,
            @RequestParam(required = false) String openNow,
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String size
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, null, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, statuses
        );
        FindNearbyStationsQuery query = filterParamParser.parseNearbyStationsQuery(
                latitude, longitude, radiusMeters, raw, page, size
        );
        return stationRestMapper.toNearbyStationResponse(
                query.origin(),
                query.radiusMeters(),
                findNearbyStationsUseCase.execute(query)
        );
    }

    @GetMapping("/{stationId}")
    public StationDetailResponse getStationDetail(@PathVariable UUID stationId) {
        return stationRestMapper.toStationDetailResponse(getStationDetailUseCase.execute(stationId));
    }

    @GetMapping("/{stationId}/availability")
    public StationAvailabilityResponse getStationAvailability(@PathVariable UUID stationId) {
        return stationRestMapper.toStationAvailabilityResponse(
                getStationAvailabilityUseCase.execute(stationId)
        );
    }
}

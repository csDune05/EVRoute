package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.application.usecase.FindNearbyStationsUseCase;
import com.evroute.charging.application.usecase.GetStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.GetStationDetailUseCase;
import com.evroute.charging.application.usecase.GetStationMapPinsUseCase;
import com.evroute.charging.application.usecase.SearchStationsUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageMetadata;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.AdministrativeAreaSummary;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.OperatorSummary;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationMapPin;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.BatterySwapAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StationQueryController.class)
@Import({
        StationFilterParamParser.class,
        StationRestMapper.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class StationQueryControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-08T03:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchStationsUseCase searchStationsUseCase;

    @MockitoBean
    private GetStationMapPinsUseCase getStationMapPinsUseCase;

    @MockitoBean
    private FindNearbyStationsUseCase findNearbyStationsUseCase;

    @MockitoBean
    private GetStationDetailUseCase getStationDetailUseCase;

    @MockitoBean
    private GetStationAvailabilityUseCase getStationAvailabilityUseCase;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"true", "false"})
    void searchStations_shouldForwardExplicitAndUnspecifiedBookableFilters(String bookable) throws Exception {
        when(searchStationsUseCase.execute(any(SearchStationsQuery.class))).thenReturn(
                new PageResult<>(List.of(), PageMetadata.of(0, 20, 0))
        );
        var request = get("/api/v1/stations");
        if (bookable != null) {
            request.param("bookable", bookable);
        }

        mockMvc.perform(request).andExpect(status().isOk());

        Boolean expected = bookable == null ? null : Boolean.valueOf(bookable);
        verify(searchStationsUseCase).execute(argThat(query ->
                Objects.equals(query.criteria().bookable(), expected)));
    }

    @Test
    void searchStations_shouldReturnPaginatedSummariesMatchingOpenApiSchema() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        StationSummary summary = sampleSummary(stationId);
        when(searchStationsUseCase.execute(any(SearchStationsQuery.class))).thenReturn(
                new PageResult<>(List.of(summary), PageMetadata.of(0, 20, 1))
        );

        mockMvc.perform(get("/api/v1/stations")
                        .param("q", "Long Biên")
                        .param("bbox", "105.70,20.90,106.00,21.20")
                        .param("serviceTypes", "CAR_CHARGING,BATTERY_SWAP")
                        .param("minPowerKw", "60")
                        .param("bookable", "true")
                        .param("sort", "maxPowerKw,desc")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(stationId.toString()))
                .andExpect(jsonPath("$.items[0].bookable").value(true))
                .andExpect(jsonPath("$.items[0].maximumPowerKw").value(120.00))
                .andExpect(jsonPath("$.items[0].openingStatus").value("OPEN"))
                .andExpect(jsonPath("$.page.page").value(0))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(1))
                .andExpect(jsonPath("$.page.first").value(true))
                .andExpect(jsonPath("$.page.last").value(true));
    }

    @Test
    void searchStations_shouldAggregateMultipleValidationErrorsIn400ProblemDetails() throws Exception {
        mockMvc.perform(get("/api/v1/stations")
                        .param("bbox", "106.00,21.20,105.70,20.90")
                        .param("minPowerKw", "120")
                        .param("maxPowerKw", "60")
                        .param("maxPriceAmount", "4000")
                        .param("sort", "invalidField,asc")
                        .param("size", "150"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("bbox", "minPowerKw", "priceType", "sort", "size")));
    }

    @Test
    void getStationMapPins_shouldReturnLightweightPinsAndTruncationFlag() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        StationMapPin pin = new StationMapPin(
                stationId,
                "VinFast AEON Mall Long Biên",
                new GeoPoint(21.0268, 105.8992),
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                new BigDecimal("120.00"),
                OpeningStatus.OPEN
        );
        when(getStationMapPinsUseCase.execute(any(GetStationMapPinsQuery.class))).thenReturn(
                new StationMapPinResult(List.of(pin), 2500L, true)
        );

        mockMvc.perform(get("/api/v1/stations/map-pins")
                        .param("bbox", "105.70,20.90,106.00,21.20")
                        .param("limit", "1000"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(stationId.toString()))
                .andExpect(jsonPath("$.items[0].bookable").value(true))
                .andExpect(jsonPath("$.items[0].location.latitude").value(21.0268))
                .andExpect(jsonPath("$.items[0].maximumPowerKw").value(120.00))
                .andExpect(jsonPath("$.items[0].openingStatus").value("OPEN"))
                .andExpect(jsonPath("$.totalElements").value(2500))
                .andExpect(jsonPath("$.truncated").value(true));
    }

    @Test
    void getStationMapPins_shouldReturn400_whenLimitExceedsMaximum() throws Exception {
        mockMvc.perform(get("/api/v1/stations/map-pins").param("limit", "2500"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("limit"));
    }

    @Test
    void findNearbyStations_shouldReturnFlatNearbySummaryWithOriginAndDistance() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        NearbyStationSummary nearby = new NearbyStationSummary(sampleSummary(stationId), 842.6);
        when(findNearbyStationsUseCase.execute(any(FindNearbyStationsQuery.class))).thenReturn(
                new PageResult<>(List.of(nearby), PageMetadata.of(0, 20, 1))
        );

        mockMvc.perform(get("/api/v1/stations/nearby")
                        .param("latitude", "21.028511")
                        .param("longitude", "105.804817")
                        .param("radiusMeters", "3000"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.origin.latitude").value(21.028511))
                .andExpect(jsonPath("$.origin.longitude").value(105.804817))
                .andExpect(jsonPath("$.radiusMeters").value(3000))
                .andExpect(jsonPath("$.items[0].id").value(stationId.toString()))
                .andExpect(jsonPath("$.items[0].distanceMeters").value(842.6))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void findNearbyStations_shouldReturn400_whenCoordinatesMissingOrRadiusInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/stations/nearby").param("radiusMeters", "50"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[*].field", hasItems("latitude", "longitude", "radiusMeters")));
    }

    @Test
    void getStationDetail_shouldReturnOpenApiCompliantJson() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID serviceId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID operatorId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        UUID chargingCapId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        UUID swapCapId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        UUID priceId = UUID.fromString("66666666-6666-6666-6666-666666666666");

        OperatorSummary operator = new OperatorSummary(operatorId, "VinFast");
        ConnectorTypeSummary ccs2 = new ConnectorTypeSummary("CCS2", "CCS Combo 2");
        StationSummary summary = sampleSummary(stationId);

        StationService service = new StationService(
                serviceId,
                operator,
                StationServiceType.CAR_CHARGING,
                StationServiceStatus.OPERATIONAL,
                NOW,
                List.of(new ChargingCapability(
                        chargingCapId, ccs2, ChargingCurrentType.DC, new BigDecimal("120.00"),
                        2, 2, 4, 4, 2,
                        AvailabilityState.AVAILABLE, AvailabilityFreshness.FRESH, NOW, NOW, NOW
                )),
                List.of(new BatterySwapCapability(
                        swapCapId, "SELEX_BP", new BigDecimal("1.50"),
                        1, 1, 12, 12, null,
                        AvailabilityState.UNKNOWN, AvailabilityFreshness.UNKNOWN, null, NOW, NOW
                )),
                List.of(new ServicePrice(
                        priceId, ServicePriceType.PER_KWH,
                        new Money(new BigDecimal("3858.00"), "VND"),
                        LocalTime.of(8, 0), LocalTime.of(17, 0),
                        "Giá điện sạc", NOW
                )),
                NOW,
                NOW
        );

        StationDetail detail = new StationDetail(
                summary,
                true,
                List.of(new DailyOpeningHours(
                        DayOfWeekCode.MONDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.TIME_RANGE, LocalTime.of(7, 0), LocalTime.of(22, 0)))
                )),
                List.of(service),
                NOW
        );

        when(getStationDetailUseCase.execute(stationId)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/stations/{stationId}", stationId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(stationId.toString()))
                .andExpect(jsonPath("$.name").value("VinFast AEON Mall Long Biên"))
                .andExpect(jsonPath("$.location.latitude").value(21.0268))
                .andExpect(jsonPath("$.location.longitude").value(105.8992))
                .andExpect(jsonPath("$.administrativeArea.code").value("LONG_BIEN"))
                .andExpect(jsonPath("$.maximumPowerKw").value(120.00))
                .andExpect(jsonPath("$.openingStatus").value("OPEN"))
                .andExpect(jsonPath("$.openingHoursKnown").value(true))
                .andExpect(jsonPath("$.openingHours[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.openingHours[0].periods[0].opensAt").value("07:00:00"))
                .andExpect(jsonPath("$.openingHours[0].periods[0].closesAt").value("22:00:00"))
                .andExpect(jsonPath("$.services[0].chargingCapabilities[0].maxPowerKw").value(120.00))
                .andExpect(jsonPath("$.services[0].chargingCapabilities[0].availabilityObservedAt").value(NOW.toString()))
                .andExpect(jsonPath("$.services[0].swapCapabilities[0].compatibleBatteryType").value("SELEX_BP"))
                .andExpect(jsonPath("$.services[0].swapCapabilities[0].readyBatteryCount").isEmpty())
                .andExpect(jsonPath("$.services[0].prices[0].startTime").value("08:00:00"))
                .andExpect(jsonPath("$.services[0].prices[0].endTime").value("17:00:00"));
    }

    @Test
    void getStationDetail_shouldReturn404ProblemDetails_whenStationNotFound() throws Exception {
        UUID stationId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(getStationDetailUseCase.execute(stationId))
                .thenThrow(new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        mockMvc.perform(get("/api/v1/stations/{stationId}", stationId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void getStationDetail_shouldReturn400ProblemDetails_whenStationIdIsNotUuid() throws Exception {
        mockMvc.perform(get("/api/v1/stations/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("stationId"));
    }

    @Test
    void getStationAvailability_shouldReturnOpenApiCompliantJson() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID serviceId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID chargingCapId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        UUID swapCapId = UUID.fromString("55555555-5555-5555-5555-555555555555");

        StationAvailability availability = new StationAvailability(
                stationId,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                List.of(new StationServiceAvailability(
                        serviceId,
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        AvailabilityState.AVAILABLE,
                        List.of(new ChargingAvailabilityItem(
                                chargingCapId, "CCS2", new BigDecimal("120.00"),
                                4, 2, AvailabilityState.AVAILABLE, AvailabilityFreshness.FRESH, NOW
                        )),
                        List.of(new BatterySwapAvailabilityItem(
                                swapCapId, "SELEX_BP", 12, null,
                                AvailabilityState.UNKNOWN, AvailabilityFreshness.UNKNOWN, null
                        ))
                )),
                NOW
        );
        when(getStationAvailabilityUseCase.execute(stationId)).thenReturn(availability);

        mockMvc.perform(get("/api/v1/stations/{stationId}/availability", stationId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.stationId").value(stationId.toString()))
                .andExpect(jsonPath("$.stationStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.state").value("AVAILABLE"))
                .andExpect(jsonPath("$.generatedAt").value(NOW.toString()))
                .andExpect(jsonPath("$.services[0].serviceId").value(serviceId.toString()))
                .andExpect(jsonPath("$.services[0].charging[0].connectorTypeCode").value("CCS2"))
                .andExpect(jsonPath("$.services[0].charging[0].observedAt").value(NOW.toString()))
                .andExpect(jsonPath("$.services[0].batterySwap[0].compatibleBatteryType").value("SELEX_BP"))
                .andExpect(jsonPath("$.services[0].batterySwap[0].readyBatteryCount").isEmpty());
    }

    @Test
    void getStationAvailability_shouldReturn404ProblemDetails_whenStationNotFound() throws Exception {
        UUID stationId = UUID.fromString("88888888-8888-8888-8888-888888888888");
        when(getStationAvailabilityUseCase.execute(stationId))
                .thenThrow(new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        mockMvc.perform(get("/api/v1/stations/{stationId}/availability", stationId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"));
    }

    private static StationSummary sampleSummary(UUID stationId) {
        UUID operatorId = UUID.fromString("33333333-3333-3333-3333-333333333333");

        return new StationSummary(
                stationId,
                "VinFast AEON Mall Long Biên",
                "27 Cổ Linh, Long Biên, Hà Nội",
                new GeoPoint(21.0268, 105.8992),
                new AdministrativeAreaSummary(12, "LONG_BIEN", "Long Biên", "Hà Nội", "DISTRICT"),
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(new OperatorSummary(operatorId, "VinFast")),
                List.of(new ConnectorTypeSummary("CCS2", "CCS Combo 2")),
                new BigDecimal("120.00"),
                OpeningStatus.OPEN,
                List.of(new PriceSummary(ServicePriceType.PER_KWH, new Money(new BigDecimal("3858.00"), "VND"))),
                "1900232389",
                null,
                NOW,
                NOW
        );
    }
}

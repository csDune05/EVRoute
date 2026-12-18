package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.application.dto.FindBestStationRouteCommand;
import com.evroute.routing.application.dto.FindCorridorStationsCommand;
import com.evroute.routing.application.dto.PlanEvTripCommand;
import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.application.usecase.FindCorridorStationsUseCase;
import com.evroute.routing.application.usecase.FindRouteToBestStationUseCase;
import com.evroute.routing.application.usecase.PlanEvTripUseCase;
import com.evroute.routing.common.constants.TraceConstants;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.CriterionDataStatus;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.RankingCriterion;
import com.evroute.routing.domain.enums.RankingPriorityPreset;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.StationStatus;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.BestStationRouteResult;
import com.evroute.routing.domain.model.entity.CorridorStationsResult;
import com.evroute.routing.domain.model.entity.EvTripPlan;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.entity.TripLeg;
import com.evroute.routing.domain.model.projection.CorridorStationOption;
import com.evroute.routing.domain.model.projection.EvaluatedStationCandidate;
import com.evroute.routing.domain.model.projection.RankedStationRoute;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.CriterionScore;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RankingWeights;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.infrastructure.config.TraceIdFilter;
import com.evroute.routing.presentation.rest.mapper.RouteRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RouteController.class)
@Import({RouteRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class RouteControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ComputePointToPointRouteUseCase computePointToPointRouteUseCase;

    @MockitoBean
    private FindRouteToBestStationUseCase findRouteToBestStationUseCase;

    @MockitoBean
    private PlanEvTripUseCase planEvTripUseCase;

    @MockitoBean
    private FindCorridorStationsUseCase findCorridorStationsUseCase;

    @Test
    void calculatePointToPointRoute_shouldReturn200WithGeoJsonLonLatOrder() throws Exception {
        GeoPoint origin = new GeoPoint(21.028511, 105.854165);
        GeoPoint dest = new GeoPoint(21.020500, 105.764000);
        PointToPointRoute route = new PointToPointRoute(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new SnappedPoint(origin, new GeoPoint(21.02850, 105.85387), 522868L, 30.39),
                new SnappedPoint(dest, new GeoPoint(21.02051, 105.76410), 105959L, 12.14),
                new RouteSummary(10963.94, 808.52, 196),
                new GeoLineString(List.of(new GeoPoint(21.02850, 105.85387), new GeoPoint(21.02051, 105.76410))),
                List.of(),
                Instant.parse("2026-12-11T10:30:00Z")
        );
        when(computePointToPointRouteUseCase.execute(any(ComputePointToPointRouteCommand.class))).thenReturn(route);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.vehicleProfile").value("CAR"))
                .andExpect(jsonPath("$.objective").value("FASTEST"))
                .andExpect(jsonPath("$.originSnap.nodeId").value(522868))
                .andExpect(jsonPath("$.originSnap.snapDistanceMeters").value(30.4))
                .andExpect(jsonPath("$.summary.distanceMeters").value(10963.9))
                .andExpect(jsonPath("$.summary.durationSeconds").value(808.5))
                .andExpect(jsonPath("$.summary.edgeCount").value(196))
                .andExpect(jsonPath("$.geometry.type").value("LineString"))
                .andExpect(jsonPath("$.geometry.coordinates[0][0]").value(105.85387))
                .andExpect(jsonPath("$.geometry.coordinates[0][1]").value(21.02850));
    }

    @Test
    void calculatePointToPointRoute_shouldReturn400_whenLatitudeOutOfRange() throws Exception {
        String invalidJson = """
                {
                  "origin": { "latitude": 95.0, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-p2p-400")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.traceId").value("trace-p2p-400"))
                .andExpect(jsonPath("$.errors[0].field").value("origin.latitude"));
    }

    @Test
    void calculatePointToPointRoute_shouldReturn404ProblemDetails_whenNoRouteFound() throws Exception {
        when(computePointToPointRouteUseCase.execute(any(ComputePointToPointRouteCommand.class)))
                .thenThrow(new DomainException(RouteErrorCode.ROUTE_NOT_FOUND));

        String requestJson = """
                {
                  "origin": { "latitude": 35.6762, "longitude": 139.6503 },
                  "destination": { "latitude": 21.0205, "longitude": 105.7640 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-p2p-404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.traceId").value("trace-p2p-404"));
    }

    @Test
    void findRouteToBestStation_shouldReturn200WithRankedStationsAndBreakdown() throws Exception {
        GeoPoint origin = new GeoPoint(21.028511, 105.854165);
        StationReadCandidate candidate = new StationReadCandidate(
                UUID.fromString("b0c3d2b3-5bc8-5b3d-afe0-f02174aa2892"),
                "Trạm sạc Hoàn Kiếm",
                "Hoàn Kiếm, Hà Nội",
                new GeoPoint(21.025, 105.853),
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(),
                List.of("CCS2"),
                List.of(),
                null,
                false,
                List.of(),
                List.of(),
                125150L,
                15.0,
                AvailabilityState.UNKNOWN,
                null,
                null,
                null,
                null,
                null
        );
        RouteSummary summary = new RouteSummary(565.2, 67.4, 8);
        EvaluatedStationCandidate evaluated = new EvaluatedStationCandidate(
                candidate, OpeningStatus.UNKNOWN, null, AvailabilityState.UNKNOWN, AvailabilityFreshness.UNKNOWN, summary
        );
        RankedStationRoute ranked = new RankedStationRoute(
                1,
                0.775,
                List.of(new CriterionScore(RankingCriterion.DISTANCE, 0.25, 565.2, 1.0, 0.25, CriterionDataStatus.KNOWN)),
                evaluated,
                summary,
                new GeoLineString(List.of(origin, candidate.location()))
        );
        BestStationRouteResult result = new BestStationRouteResult(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new SnappedPoint(origin, origin, 522868L, 30.4),
                RankingWeights.forPreset(RankingPriorityPreset.BALANCED),
                12,
                List.of(ranked),
                Instant.parse("2026-12-14T07:00:00Z")
        );
        when(findRouteToBestStationUseCase.execute(any(FindBestStationRouteCommand.class))).thenReturn(result);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/to-best-station")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluatedCandidateCount").value(12))
                .andExpect(jsonPath("$.effectiveWeights.travelTime").value(0.3))
                .andExpect(jsonPath("$.recommendations[0].rank").value(1))
                .andExpect(jsonPath("$.recommendations[0].station.name").value("Trạm sạc Hoàn Kiếm"))
                .andExpect(jsonPath("$.recommendations[0].route.distanceMeters").value(565.2))
                .andExpect(jsonPath("$.recommendations[0].scoreBreakdown[0].criterion").value("DISTANCE"));
    }

    @Test
    void findRouteToBestStation_shouldReturn400_whenCustomPresetMissingWeights() throws Exception {
        String invalidJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "vehicleProfile": "CAR",
                  "ranking": { "priorityPreset": "CUSTOM" }
                }
                """;

        mockMvc.perform(post("/api/v1/routes/to-best-station")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-best-400")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("ranking.weights"));
    }

    @Test
    void findRouteToBestStation_shouldReturn404_whenNoSuitableStationFound() throws Exception {
        when(findRouteToBestStationUseCase.execute(any(FindBestStationRouteCommand.class)))
                .thenThrow(new DomainException(RouteErrorCode.NO_SUITABLE_STATION_FOUND));

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "vehicleProfile": "CAR",
                  "filters": { "minPowerKw": 500 }
                }
                """;

        mockMvc.perform(post("/api/v1/routes/to-best-station")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-best-404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("NO_SUITABLE_STATION_FOUND"))
                .andExpect(jsonPath("$.traceId").value("trace-best-404"));
    }

    @Test
    void planEvTrip_shouldReturn200WithDirectTripResponse() throws Exception {
        EvTripPlan plan = new EvTripPlan(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                false,
                10963.9,
                808.5,
                0.0,
                808.5,
                1.81,
                80.0,
                77.0,
                List.of(new TripLeg(1, "Điểm xuất phát", "Điểm đích", 10963.9, 808.5, 1.81, 80.0, 77.0, null)),
                List.of(),
                Instant.parse("2026-12-14T08:00:00Z")
        );
        when(planEvTripUseCase.execute(any(PlanEvTripCommand.class))).thenReturn(plan);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR",
                  "vehicleEnergy": {
                    "batteryCapacityKwh": 59.6,
                    "currentSocPercent": 80,
                    "consumptionKwhPer100Km": 16.5
                  },
                  "includeGeometry": false
                }
                """;

        mockMvc.perform(post("/api/v1/routes/plan-trip")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargingRequired").value(false))
                .andExpect(jsonPath("$.totalDistanceMeters").value(10963.9))
                .andExpect(jsonPath("$.legs[0].legIndex").value(1))
                .andExpect(jsonPath("$.chargingStops").isEmpty());
    }

    @Test
    void planEvTrip_shouldReturn422ProblemDetails_whenUnreachableWithBattery() throws Exception {
        when(planEvTripUseCase.execute(any(PlanEvTripCommand.class)))
                .thenThrow(new DomainException(RouteErrorCode.UNREACHABLE_WITH_BATTERY));

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.258100, "longitude": 105.849500 },
                  "vehicleProfile": "CAR",
                  "vehicleEnergy": {
                    "batteryCapacityKwh": 10.0,
                    "currentSocPercent": 15.5,
                    "minArrivalSocPercent": 15,
                    "targetChargeSocPercent": 80,
                    "consumptionKwhPer100Km": 30.0
                  }
                }
                """;

        mockMvc.perform(post("/api/v1/routes/plan-trip")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-trip-422")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNREACHABLE_WITH_BATTERY"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.traceId").value("trace-trip-422"));
    }

    @Test
    void planEvTrip_shouldReturnFeasibilityFields_whenViaStationIdsProvided() throws Exception {
        UUID viaId = UUID.randomUUID();
        EvTripPlan plan = new EvTripPlan(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                false,
                "Pin khi tới trạm A dự kiến chỉ còn 6.5%, thấp hơn ngưỡng an toàn tối thiểu 15.0%.",
                true,
                14200.0,
                1050.0,
                900.0,
                1950.0,
                2.34,
                20.0,
                68.0,
                List.of(
                        new TripLeg(1, "Điểm xuất phát", "Trạm A", 6200.0, 480.0, 1.02, 20.0, 6.5, null),
                        new TripLeg(2, "Trạm A", "Điểm đích", 8000.0, 570.0, 1.32, 80.0, 68.0, null)
                ),
                List.of(),
                Instant.parse("2026-12-16T08:00:00Z")
        );
        when(planEvTripUseCase.execute(any(PlanEvTripCommand.class))).thenReturn(plan);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR",
                  "vehicleEnergy": {
                    "batteryCapacityKwh": 41.9,
                    "currentSocPercent": 20,
                    "consumptionKwhPer100Km": 15.0
                  },
                  "viaStationIds": ["%s"]
                }
                """.formatted(viaId);

        mockMvc.perform(post("/api/v1/routes/plan-trip")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feasible").value(false))
                .andExpect(jsonPath("$.infeasibilityReason").value(
                        "Pin khi tới trạm A dự kiến chỉ còn 6.5%, thấp hơn ngưỡng an toàn tối thiểu 15.0%."
                ))
                .andExpect(jsonPath("$.legs.length()").value(2));
    }

    @Test
    void findCorridorStations_shouldReturn200WithDetourMetrics() throws Exception {
        GeoPoint origin = new GeoPoint(21.028511, 105.854165);
        GeoPoint dest = new GeoPoint(21.020500, 105.764000);
        GeoPoint stationLoc = new GeoPoint(21.025000, 105.810000);
        UUID stationId = UUID.randomUUID();

        StationReadCandidate candidate = new StationReadCandidate(
                stationId, "Trạm Dọc Đường", "Cầu Giấy, Hà Nội", stationLoc, StationStatus.ACTIVE,
                true, "Asia/Ho_Chi_Minh", List.of(), List.of("CCS2"), List.of(),
                null, false, List.of(), List.of(), 150L, 12.0,
                AvailabilityState.AVAILABLE, 4, 2, null, null, Instant.parse("2026-12-16T08:00:00Z")
        );
        EvaluatedStationCandidate evaluated = new EvaluatedStationCandidate(
                candidate, OpeningStatus.OPEN, null, AvailabilityState.AVAILABLE,
                AvailabilityFreshness.FRESH, new RouteSummary(5200.0, 410.0, 60)
        );
        CorridorStationsResult result = new CorridorStationsResult(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new SnappedPoint(origin, origin, 100L, 10.0),
                new SnappedPoint(dest, dest, 200L, 12.0),
                new RouteSummary(10000.0, 780.0, 150),
                null,
                2000,
                1,
                List.of(new CorridorStationOption(1, evaluated, 5200.0, 410.0, 5300.0, 420.0, 500.0, 50.0)),
                Instant.parse("2026-12-16T08:00:00Z")
        );
        when(findCorridorStationsUseCase.execute(any(FindCorridorStationsCommand.class))).thenReturn(result);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR",
                  "corridorBufferMeters": 2000,
                  "limit": 5
                }
                """;

        mockMvc.perform(post("/api/v1/routes/corridor-stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluatedCandidateCount").value(1))
                .andExpect(jsonPath("$.stations[0].rank").value(1))
                .andExpect(jsonPath("$.stations[0].station.stationId").value(stationId.toString()))
                .andExpect(jsonPath("$.stations[0].detourDistanceMeters").value(500.0))
                .andExpect(jsonPath("$.stations[0].detourDurationSeconds").value(50.0));
    }

    @Test
    void findCorridorStations_shouldReturn400_whenCorridorBufferTooSmall() throws Exception {
        String invalidJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR",
                  "corridorBufferMeters": 100
                }
                """;

        mockMvc.perform(post("/api/v1/routes/corridor-stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}

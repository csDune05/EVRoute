package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.ActiveRouteContext;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.RecentStationReference;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.model.ToolExecutionOutcome;
import com.evroute.assistant.domain.service.HanoiLandmarkDirectory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EvRouteToolRegistryAdapterTest {

    @Mock
    private ChargingServiceClient chargingClient;

    @Mock
    private RoutingServiceClient routingClient;

    @Mock
    private IamServiceClient iamClient;

    @Mock
    private HanoiOsmPlaceClient osmPlaceClient;

    private ObjectMapper objectMapper;
    private EvRouteToolRegistryAdapter adapter;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        adapter = new EvRouteToolRegistryAdapter(
                chargingClient,
                routingClient,
                iamClient,
                new HanoiLandmarkDirectory(),
                osmPlaceClient,
                objectMapper
        );
    }

    @Test
    void execute_shouldStripGeoJsonFromLlmSummaryWhileKeepingFullPayloadInMapAction() {
        String rawRoutingJson = """
                {
                  "vehicleProfile": "CAR",
                  "routeObjective": "FASTEST",
                  "evaluatedCandidateCount": 12,
                  "recommendations": [
                    {
                      "rank": 1,
                      "totalScore": 0.912,
                      "station": {
                        "stationId": "11111111-1111-1111-1111-111111111111",
                        "name": "VinFast Cầu Giấy",
                        "address": "123 Cầu Giấy, Hà Nội",
                        "serviceTypes": ["CAR_CHARGING"],
                        "maximumPowerKw": 120.0,
                        "openingStatus": "OPEN",
                        "availabilityState": "AVAILABLE",
                        "totalAvailablePorts": 4
                      },
                      "route": {
                        "distanceMeters": 2400.0,
                        "durationSeconds": 360.0,
                        "edgeCount": 42
                      },
                      "geometry": {
                        "type": "LineString",
                        "coordinates": [[105.78, 21.03], [105.79, 21.04]]
                      }
                    }
                  ]
                }
                """;
        JsonNode routingResponse = objectMapper.readTree(rawRoutingJson);
        when(routingClient.findBestChargingStation(any(), anyString())).thenReturn(routingResponse);

        ClientMapContext mapCtx = new ClientMapContext(new GeoPoint(21.03, 105.78), null, null, null);
        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-best", "find_best_charging_station", Map.of("priorityPreset", "BALANCED")),
                new ToolExecutionContext(mapCtx, null, "trace-best")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("VinFast Cầu Giấy");
        assertThat(outcome.llmPayloadJson()).doesNotContain("LineString");
        assertThat(outcome.llmPayloadJson()).doesNotContain("coordinates");
        assertThat(outcome.mapActions()).hasSize(1);
        assertThat(outcome.mapActions().getFirst().type()).isEqualTo(MapActionType.SHOW_BEST_STATIONS);
        assertThat(outcome.mapActions().getFirst().payload()).containsKey("bestStationResult");
    }

    @Test
    void execute_shouldResolveHanoiLandmarkLocally() {
        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-lm", "resolve_hanoi_landmark", Map.of("placeName", "Sân bay Nội Bài")),
                new ToolExecutionContext(null, null, "trace-lm")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("21.218715");
    }

    @Test
    void execute_shouldFailGracefullyWhenGuestCallsGetMySavedVehicles() {
        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-veh", "get_my_saved_vehicles", Map.of()),
                new ToolExecutionContext(null, null, "trace-veh")
        );

        assertThat(outcome.succeeded()).isFalse();
        assertThat(adapter.definitions(false)).noneMatch(d -> d.name().equals("get_my_saved_vehicles"));
        assertThat(adapter.definitions(true)).anyMatch(d -> d.name().equals("get_my_saved_vehicles"));
    }

    @Test
    void execute_shouldHighlightStationsAlongRoute_usingActiveRouteContext() {
        String corridorJson = """
                {
                  "baseRouteSummary": { "distanceMeters": 12000.0, "durationSeconds": 900.0, "edgeCount": 140 },
                  "evaluatedCandidateCount": 2,
                  "stations": [
                    {
                      "rank": 1,
                      "station": {
                        "stationId": "22222222-2222-2222-2222-222222222222",
                        "name": "VinFast Duy Tân",
                        "address": "Duy Tân, Cầu Giấy",
                        "location": { "latitude": 21.0301, "longitude": 105.7832 },
                        "serviceTypes": ["CAR_CHARGING"],
                        "maximumPowerKw": 60.0,
                        "openingStatus": "OPEN",
                        "availabilityState": "AVAILABLE",
                        "totalAvailablePorts": 3
                      },
                      "distanceFromOriginMeters": 5400.0,
                      "durationFromOriginSeconds": 420.0,
                      "distanceToDestinationMeters": 7100.0,
                      "durationToDestinationSeconds": 540.0,
                      "detourDistanceMeters": 500.0,
                      "detourDurationSeconds": 60.0
                    }
                  ]
                }
                """;
        when(routingClient.findCorridorStations(any(), anyString())).thenReturn(objectMapper.readTree(corridorJson));

        ActiveRouteContext activeRoute = new ActiveRouteContext(
                new GeoPoint(21.0285, 105.8542), "Hoàn Kiếm",
                new GeoPoint(21.0205, 105.7640), "Mỹ Đình",
                "CAR", "FASTEST", 41.9, 30.0, 15.0, 80.0, 15.0, 60.0
        );
        ClientMapContext mapCtx = new ClientMapContext(null, null, null, null, activeRoute, List.of());

        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-corridor", "find_stations_along_route", Map.of()),
                new ToolExecutionContext(mapCtx, null, "trace-corridor")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("VinFast Duy Tân");
        assertThat(outcome.llmPayloadJson()).contains("detourKm");
        assertThat(outcome.mapActions()).hasSize(1);
        assertThat(outcome.mapActions().getFirst().type()).isEqualTo(MapActionType.HIGHLIGHT_STATIONS);
    }

    @Test
    void execute_shouldPlanViaStationTrip_resolvingStationIndexAndFeasibility() {
        UUID stationId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        String tripJson = """
                {
                  "vehicleProfile": "CAR",
                  "routeObjective": "FASTEST",
                  "feasible": false,
                  "infeasibilityReason": "Pin khi tới trạm VinFast Duy Tân dự kiến chỉ còn 8.0%, thấp hơn ngưỡng an toàn tối thiểu 15.0%.",
                  "chargingRequired": true,
                  "totalDistanceMeters": 13500.0,
                  "totalDrivingSeconds": 1020.0,
                  "totalChargingSeconds": 1200.0,
                  "totalTripSeconds": 2220.0,
                  "estimatedTotalEnergyKwh": 2.03,
                  "startingSocPercent": 15.0,
                  "estimatedFinalArrivalSocPercent": 71.0,
                  "legs": [
                    { "legIndex": 1, "fromLabel": "Điểm xuất phát", "toLabel": "VinFast Duy Tân", "distanceMeters": 6000.0, "durationSeconds": 480.0, "departureSocPercent": 15.0, "arrivalSocPercent": 8.0 },
                    { "legIndex": 2, "fromLabel": "VinFast Duy Tân", "toLabel": "Điểm đích", "distanceMeters": 7500.0, "durationSeconds": 540.0, "departureSocPercent": 80.0, "arrivalSocPercent": 71.0 }
                  ],
                  "chargingStops": [
                    {
                      "stopOrder": 1,
                      "station": { "stationId": "33333333-3333-3333-3333-333333333333", "name": "VinFast Duy Tân", "address": "Cầu Giấy" },
                      "arrivalSocPercent": 8.0,
                      "targetSocPercent": 80.0,
                      "estimatedChargePowerKw": 60.0,
                      "estimatedChargingSeconds": 1200.0,
                      "detourDistanceMeters": 700.0
                    }
                  ]
                }
                """;
        when(routingClient.planEvTrip(any(), anyString())).thenReturn(objectMapper.readTree(tripJson));

        ActiveRouteContext activeRoute = new ActiveRouteContext(
                new GeoPoint(21.0285, 105.8542), "Hoàn Kiếm",
                new GeoPoint(21.0205, 105.7640), "Mỹ Đình",
                "CAR", "FASTEST", 41.9, 15.0, 15.0, 80.0, 15.0, 60.0
        );
        List<RecentStationReference> recent = List.of(
                new RecentStationReference(1, "11111111-1111-1111-1111-111111111111", "Trạm 1", "Hà Nội", 21.03, 105.80),
                new RecentStationReference(2, stationId.toString(), "VinFast Duy Tân", "Cầu Giấy", 21.0301, 105.7832)
        );
        ClientMapContext mapCtx = new ClientMapContext(null, null, null, null, activeRoute, recent);

        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-via", "plan_trip_via_station", Map.of("stationIndex", 2)),
                new ToolExecutionContext(mapCtx, null, "trace-via")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("\"feasible\":false");
        assertThat(outcome.llmPayloadJson()).contains("thấp hơn ngưỡng an toàn");
        assertThat(outcome.mapActions()).hasSize(1);
        assertThat(outcome.mapActions().getFirst().type()).isEqualTo(MapActionType.SHOW_EV_TRIP_PLAN);
    }

    @Test
    void execute_shouldMatchStationsNearCafeAndEmitHighlightFilterAction() {
        String nearbyJson = """
                {
                  "items": [
                    {
                      "id": "44444444-4444-4444-4444-444444444444",
                      "name": "Trạm Sạc Cầu Giấy",
                      "address": "25 Duy Tân, Cầu Giấy",
                      "status": "ACTIVE",
                      "openingStatus": "OPEN",
                      "serviceTypes": ["CAR_CHARGING"],
                      "maximumPowerKw": 60.0,
                      "distanceMeters": 850.0,
                      "location": { "latitude": 21.0300, "longitude": 105.7830 }
                    }
                  ]
                }
                """;
        when(chargingClient.findNearbyStations(
                anyDouble(), anyDouble(), anyInt(), any(), any(), any(), any(), anyInt(), anyString()
        )).thenReturn(objectMapper.readTree(nearbyJson));
        when(osmPlaceClient.findNearbyAmenities(any(GeoPoint.class), anyInt(), anyString()))
                .thenReturn(List.of(new HanoiOsmPlaceClient.OsmPlace(
                        "Highlands Coffee Duy Tân", "CAFE", "Duy Tân", new GeoPoint(21.0305, 105.7832)
                )));

        ClientMapContext mapCtx = new ClientMapContext(new GeoPoint(21.030, 105.780), null, null, null);
        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-cafe", "find_stations_near_amenity", Map.of("amenityCategory", "CAFE")),
                new ToolExecutionContext(mapCtx, null, "trace-cafe")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("Highlands Coffee Duy Tân");
        assertThat(outcome.mapActions()).hasSize(1);
        assertThat(outcome.mapActions().getFirst().type()).isEqualTo(MapActionType.HIGHLIGHT_STATIONS);
        assertThat(outcome.mapActions().getFirst().payload().get("filterOnlyDefault")).isEqualTo(true);
    }

    @Test
    void execute_shouldFallbackToOsmNominatimWhenLandmarkNotInStaticDirectory() {
        when(osmPlaceClient.geocodeHanoiPlace("Highlands Coffee Duy Tân"))
                .thenReturn(Optional.of(new HanoiOsmPlaceClient.OsmPlace(
                        "Highlands Coffee Duy Tân", "cafe", "Cầu Giấy, Hà Nội", new GeoPoint(21.0305, 105.7832)
                )));

        ToolExecutionOutcome outcome = adapter.execute(
                new LlmToolCall("call-osm", "resolve_hanoi_landmark", Map.of("placeName", "Highlands Coffee Duy Tân")),
                new ToolExecutionContext(null, null, "trace-osm")
        );

        assertThat(outcome.succeeded()).isTrue();
        assertThat(outcome.llmPayloadJson()).contains("21.0305");
        assertThat(outcome.llmPayloadJson()).contains("OSM_NOMINATIM");
    }
}


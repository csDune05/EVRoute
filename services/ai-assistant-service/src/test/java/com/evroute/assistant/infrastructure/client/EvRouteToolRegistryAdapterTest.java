package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.LlmToolCall;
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

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
}


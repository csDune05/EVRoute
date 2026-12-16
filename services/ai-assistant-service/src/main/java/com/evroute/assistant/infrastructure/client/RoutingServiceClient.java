package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class RoutingServiceClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public RoutingServiceClient(
            @Qualifier("upstreamRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.baseUrl = trimTrailingSlash(properties.upstream().routingServiceUrl());
    }

    public JsonNode calculatePointToPointRoute(Map<String, Object> requestBody, String traceId) {
        return postJson(baseUrl + "/api/v1/routes/point-to-point", requestBody, traceId);
    }

    public JsonNode findBestChargingStation(Map<String, Object> requestBody, String traceId) {
        return postJson(baseUrl + "/api/v1/routes/to-best-station", requestBody, traceId);
    }

    public JsonNode planEvTrip(Map<String, Object> requestBody, String traceId) {
        return postJson(baseUrl + "/api/v1/routes/plan-trip", requestBody, traceId);
    }

    public JsonNode findCorridorStations(Map<String, Object> requestBody, String traceId) {
        return postJson(baseUrl + "/api/v1/routes/corridor-stations", requestBody, traceId);
    }

    private JsonNode postJson(String url, Map<String, Object> requestBody, String traceId) {
        String raw = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header(TraceConstants.TRACE_ID_HEADER, traceId != null ? traceId : TraceConstants.generateTraceId())
                .body(requestBody)
                .retrieve()
                .body(String.class);

        return objectMapper.readTree(raw == null || raw.isBlank() ? "{}" : raw);
    }

    private static String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}


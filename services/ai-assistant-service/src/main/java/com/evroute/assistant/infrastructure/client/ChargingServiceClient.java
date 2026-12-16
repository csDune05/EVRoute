package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.constants.TraceConstants;
import com.evroute.assistant.infrastructure.config.AssistantProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Component
public class ChargingServiceClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public ChargingServiceClient(
            @Qualifier("upstreamRestClient") RestClient restClient,
            ObjectMapper objectMapper,
            AssistantProperties properties
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.baseUrl = trimTrailingSlash(properties.upstream().chargingServiceUrl());
    }

    public JsonNode searchStations(
            String query,
            List<String> serviceTypes,
            List<String> currentTypes,
            Double minPowerKw,
            Boolean openNow,
            String bbox,
            int size,
            String sort,
            String traceId
    ) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/api/v1/stations")
                .queryParam("page", 0)
                .queryParam("size", Math.clamp(size, 1, 20));

        if (query != null && !query.isBlank()) {
            builder.queryParam("q", query.trim());
        }
        if (serviceTypes != null && !serviceTypes.isEmpty()) {
            builder.queryParam("serviceTypes", String.join(",", serviceTypes));
        }
        if (currentTypes != null && !currentTypes.isEmpty()) {
            builder.queryParam("currentTypes", String.join(",", currentTypes));
        }
        if (minPowerKw != null && minPowerKw > 0) {
            builder.queryParam("minPowerKw", minPowerKw);
        }
        if (openNow != null) {
            builder.queryParam("openNow", openNow);
            if (openNow) {
                builder.queryParam("includeUnknownOpeningHours", true);
            }
        }
        if (bbox != null && !bbox.isBlank()) {
            builder.queryParam("bbox", bbox.trim());
        }
        if (sort != null && !sort.isBlank()) {
            builder.queryParam("sort", sort.trim());
        }

        return getJson(builder.build().encode().toUri(), traceId);
    }

    public JsonNode findNearbyStations(
            double latitude,
            double longitude,
            int radiusMeters,
            List<String> serviceTypes,
            List<String> currentTypes,
            Double minPowerKw,
            Boolean openNow,
            int size,
            String traceId
    ) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/api/v1/stations/nearby")
                .queryParam("latitude", latitude)
                .queryParam("longitude", longitude)
                .queryParam("radiusMeters", Math.clamp(radiusMeters, 100, 50_000))
                .queryParam("page", 0)
                .queryParam("size", Math.clamp(size, 1, 20));

        if (serviceTypes != null && !serviceTypes.isEmpty()) {
            builder.queryParam("serviceTypes", String.join(",", serviceTypes));
        }
        if (currentTypes != null && !currentTypes.isEmpty()) {
            builder.queryParam("currentTypes", String.join(",", currentTypes));
        }
        if (minPowerKw != null && minPowerKw > 0) {
            builder.queryParam("minPowerKw", minPowerKw);
        }
        if (openNow != null) {
            builder.queryParam("openNow", openNow);
            if (openNow) {
                builder.queryParam("includeUnknownOpeningHours", true);
            }
        }

        return getJson(builder.build().encode().toUri(), traceId);
    }

    public JsonNode getStationDetail(UUID stationId, String traceId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/api/v1/stations/{stationId}")
                .buildAndExpand(stationId)
                .toUri();
        return getJson(uri, traceId);
    }

    public JsonNode getStationAvailability(UUID stationId, String traceId) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/api/v1/stations/{stationId}/availability")
                .buildAndExpand(stationId)
                .toUri();
        return getJson(uri, traceId);
    }

    private JsonNode getJson(URI uri, String traceId) {
        String raw = restClient.get()
                .uri(uri)
                .accept(MediaType.APPLICATION_JSON)
                .header(TraceConstants.TRACE_ID_HEADER, traceId != null ? traceId : TraceConstants.generateTraceId())
                .retrieve()
                .body(String.class);

        return objectMapper.readTree(raw == null || raw.isBlank() ? "{}" : raw);
    }

    private static String trimTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}


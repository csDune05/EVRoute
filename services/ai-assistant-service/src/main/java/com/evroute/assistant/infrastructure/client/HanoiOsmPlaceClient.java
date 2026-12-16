package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.infrastructure.config.RestClientConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class HanoiOsmPlaceClient {

    private static final String NOMINATIM_SEARCH_URL = "https://nominatim.openstreetmap.org/search";
    private static final String OVERPASS_INTERPRETER_URL = "https://overpass-api.de/api/interpreter";
    private static final String USER_AGENT = "EVRoute-Assistant/1.0 (Hanoi EV Charging Navigation)";
    private static final String HANOI_VIEWBOX = "105.28,21.39,106.03,20.56";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);
    private static final int MAX_CACHE_ENTRIES = 200;
    private static final int MAX_AMENITY_ELEMENTS = 40;

    private final RestClient osmRestClient;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Map<String, CacheEntry<Optional<OsmPlace>>> geocodeCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<List<OsmPlace>>> amenityCache = new ConcurrentHashMap<>();

    public record OsmPlace(
            String name,
            String category,
            String displayAddress,
            GeoPoint location
    ) {
    }

    public HanoiOsmPlaceClient(
            @Qualifier(RestClientConfig.OSM_REST_CLIENT) RestClient osmRestClient,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.osmRestClient = osmRestClient;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public Optional<OsmPlace> geocodeHanoiPlace(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }

        String cacheKey = query.trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now(clock);
        CacheEntry<Optional<OsmPlace>> cached = geocodeCache.get(cacheKey);
        if (cached != null && !cached.isExpired(now)) {
            return cached.value();
        }

        try {
            URI uri = UriComponentsBuilder.fromUriString(NOMINATIM_SEARCH_URL)
                    .queryParam("q", query.trim() + ", Hà Nội, Việt Nam")
                    .queryParam("format", "jsonv2")
                    .queryParam("limit", 3)
                    .queryParam("countrycodes", "vn")
                    .queryParam("viewbox", HANOI_VIEWBOX)
                    .queryParam("bounded", 1)
                    .queryParam("accept-language", "vi")
                    .build()
                    .encode()
                    .toUri();

            String raw = osmRestClient.get()
                    .uri(uri)
                    .header("User-Agent", USER_AGENT)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(String.class);

            Optional<OsmPlace> result = parseFirstNominatimPlace(raw, query.trim());
            putBounded(geocodeCache, cacheKey, new CacheEntry<>(result, now.plus(CACHE_TTL)));

            return result;
        } catch (Exception ex) {
            log.debug("OSM Nominatim fallback lookup failed for '{}': {}", query, ex.getMessage());
            return Optional.empty();
        }
    }

    public List<OsmPlace> findNearbyAmenities(GeoPoint center, int radiusMeters, String amenityCategory) {
        if (center == null || amenityCategory == null || amenityCategory.isBlank()) {
            return List.of();
        }

        int clampedRadius = Math.clamp(radiusMeters, 300, 10_000);
        String normalizedCategory = amenityCategory.trim().toUpperCase(Locale.ROOT);
        String cacheKey = String.format(
                Locale.ROOT,
                "%.3f:%.3f:%d:%s",
                center.latitude(),
                center.longitude(),
                clampedRadius,
                normalizedCategory
        );

        Instant now = Instant.now(clock);
        CacheEntry<List<OsmPlace>> cached = amenityCache.get(cacheKey);
        if (cached != null && !cached.isExpired(now)) {
            return cached.value();
        }

        String selector = buildOverpassSelector(normalizedCategory, clampedRadius, center);
        if (selector == null) {
            return List.of();
        }

        String overpassQuery = "[out:json][timeout:4];(" + selector + ");out center " + MAX_AMENITY_ELEMENTS + ";";

        try {
            String raw = osmRestClient.post()
                    .uri(OVERPASS_INTERPRETER_URL)
                    .header("User-Agent", USER_AGENT)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body("data=" + URLEncoder.encode(overpassQuery, StandardCharsets.UTF_8))
                    .retrieve()
                    .body(String.class);

            List<OsmPlace> places = parseOverpassPlaces(raw, normalizedCategory);
            putBounded(amenityCache, cacheKey, new CacheEntry<>(places, now.plus(CACHE_TTL)));

            return places;
        } catch (Exception ex) {
            log.debug("OSM Overpass amenity lookup failed for {} near ({}, {}): {}",
                    normalizedCategory, center.latitude(), center.longitude(), ex.getMessage());
            return List.of();
        }
    }

    private Optional<OsmPlace> parseFirstNominatimPlace(String rawJson, String fallbackName) {
        if (rawJson == null || rawJson.isBlank()) {
            return Optional.empty();
        }

        JsonNode root = objectMapper.readTree(rawJson);
        if (!root.isArray() || root.isEmpty()) {
            return Optional.empty();
        }

        JsonNode first = root.get(0);
        double lat = first.path("lat").asDouble(Double.NaN);
        double lon = first.path("lon").asDouble(Double.NaN);
        if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
            return Optional.empty();
        }

        String name = first.path("name").asString("");
        String displayName = first.path("display_name").asString("");
        String resolvedName = !name.isBlank() ? name : fallbackName;

        return Optional.of(new OsmPlace(
                resolvedName,
                first.path("type").asString("place"),
                displayName,
                new GeoPoint(lat, lon)
        ));
    }

    private List<OsmPlace> parseOverpassPlaces(String rawJson, String category) {
        if (rawJson == null || rawJson.isBlank()) {
            return List.of();
        }

        JsonNode elements = objectMapper.readTree(rawJson).path("elements");
        if (!elements.isArray()) {
            return List.of();
        }

        List<OsmPlace> results = new ArrayList<>();
        for (JsonNode el : elements) {
            JsonNode tags = el.path("tags");
            String name = tags.path("name").asString("").trim();
            if (name.isBlank()) {
                continue;
            }

            double lat;
            double lon;
            if (el.hasNonNull("lat") && el.hasNonNull("lon")) {
                lat = el.path("lat").asDouble(Double.NaN);
                lon = el.path("lon").asDouble(Double.NaN);
            } else {
                JsonNode centerNode = el.path("center");
                lat = centerNode.path("lat").asDouble(Double.NaN);
                lon = centerNode.path("lon").asDouble(Double.NaN);
            }

            if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
                continue;
            }

            String street = tags.path("addr:street").asString("").trim();
            results.add(new OsmPlace(name, category, street, new GeoPoint(lat, lon)));
        }

        return List.copyOf(results);
    }

    private static String buildOverpassSelector(String category, int radiusMeters, GeoPoint center) {
        String around = String.format(Locale.ROOT, "(around:%d,%.6f,%.6f)", radiusMeters, center.latitude(), center.longitude());

        return switch (category) {
            case "CAFE" -> "node[\"amenity\"=\"cafe\"][\"name\"]" + around
                    + ";way[\"amenity\"=\"cafe\"][\"name\"]" + around;
            case "RESTAURANT" -> "node[\"amenity\"~\"restaurant|fast_food\"][\"name\"]" + around
                    + ";way[\"amenity\"~\"restaurant|fast_food\"][\"name\"]" + around;
            case "MALL" -> "node[\"shop\"~\"mall|department_store\"][\"name\"]" + around
                    + ";way[\"shop\"~\"mall|department_store\"][\"name\"]" + around;
            case "SUPERMARKET" -> "node[\"shop\"=\"supermarket\"][\"name\"]" + around
                    + ";way[\"shop\"=\"supermarket\"][\"name\"]" + around;
            case "HOSPITAL" -> "node[\"amenity\"~\"hospital|clinic\"][\"name\"]" + around
                    + ";way[\"amenity\"~\"hospital|clinic\"][\"name\"]" + around;
            case "PARK" -> "node[\"leisure\"=\"park\"][\"name\"]" + around
                    + ";way[\"leisure\"=\"park\"][\"name\"]" + around;
            case "PARKING" -> "node[\"amenity\"=\"parking\"][\"name\"]" + around
                    + ";way[\"amenity\"=\"parking\"][\"name\"]" + around;
            case "UNIVERSITY" -> "node[\"amenity\"=\"university\"][\"name\"]" + around
                    + ";way[\"amenity\"=\"university\"][\"name\"]" + around;
            default -> null;
        };
    }

    private static <T> void putBounded(Map<String, CacheEntry<T>> cache, String key, CacheEntry<T> entry) {
        if (cache.size() >= MAX_CACHE_ENTRIES) {
            cache.clear();
        }
        cache.put(key, entry);
    }

    private record CacheEntry<T>(T value, Instant expiresAt) {

        boolean isExpired(Instant now) {
            return now.isAfter(expiresAt);
        }
    }
}

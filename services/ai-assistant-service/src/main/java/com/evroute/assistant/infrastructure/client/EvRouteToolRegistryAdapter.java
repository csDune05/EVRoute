package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.ActiveRouteContext;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.RecentStationReference;
import com.evroute.assistant.domain.model.ToolExecutionContext;
import com.evroute.assistant.domain.model.ToolExecutionOutcome;
import com.evroute.assistant.domain.port.out.AssistantToolPort;
import com.evroute.assistant.domain.service.HanoiLandmarkDirectory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EvRouteToolRegistryAdapter implements AssistantToolPort {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final double DEFAULT_CAR_BATTERY_KWH = 41.9;
    private static final double DEFAULT_CAR_CONSUMPTION_KWH_100KM = 15.0;
    private static final double DEFAULT_MOTO_BATTERY_KWH = 3.5;
    private static final double DEFAULT_MOTO_CONSUMPTION_KWH_100KM = 1.9;

    private final ChargingServiceClient chargingClient;
    private final RoutingServiceClient routingClient;
    private final IamServiceClient iamClient;
    private final HanoiLandmarkDirectory landmarkDirectory;
    private final HanoiOsmPlaceClient osmPlaceClient;
    private final ObjectMapper objectMapper;

    @Override
    public List<LlmToolDefinition> definitions(boolean includeAuthenticatedTools) {
        return ToolDefinitionCatalog.buildDefinitions(includeAuthenticatedTools);
    }

    @Override
    public ToolExecutionOutcome execute(LlmToolCall toolCall, ToolExecutionContext context) {
        String name = toolCall.name();
        Map<String, Object> args = toolCall.arguments();

        try {
            return switch (name) {
                case ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK -> executeResolveLandmark(args);
                case ToolDefinitionCatalog.TOOL_SEARCH_STATIONS -> executeSearchStations(args, context);
                case ToolDefinitionCatalog.TOOL_FIND_NEARBY_STATIONS -> executeFindNearbyStations(args, context);
                case ToolDefinitionCatalog.TOOL_FIND_STATIONS_NEAR_AMENITY -> executeFindStationsNearAmenity(args, context);
                case ToolDefinitionCatalog.TOOL_GET_STATION_DETAIL -> executeGetStationDetail(args, context);
                case ToolDefinitionCatalog.TOOL_ROUTE_POINT_TO_POINT -> executePointToPoint(args, context);
                case ToolDefinitionCatalog.TOOL_FIND_BEST_STATION -> executeFindBestStation(args, context);
                case ToolDefinitionCatalog.TOOL_FIND_STATIONS_ALONG_ROUTE -> executeFindStationsAlongRoute(args, context);
                case ToolDefinitionCatalog.TOOL_PLAN_EV_TRIP -> executePlanEvTrip(args, context);
                case ToolDefinitionCatalog.TOOL_PLAN_TRIP_VIA_STATION -> executePlanTripViaStation(args, context);
                case ToolDefinitionCatalog.TOOL_GET_MY_VEHICLES -> executeGetMyVehicles(context);
                default -> ToolExecutionOutcome.failure(
                        name,
                        "Công cụ không tồn tại: " + name,
                        toJson(Map.of("error", "Unknown tool: " + name))
                );
            };
        } catch (RestClientResponseException ex) {
            log.warn("Upstream tool {} failed with HTTP {}", name, ex.getStatusCode().value());
            String detail = extractProblemDetail(ex.getResponseBodyAsString());
            return ToolExecutionOutcome.failure(
                    name,
                    "Dịch vụ nền trả lỗi HTTP " + ex.getStatusCode().value(),
                    toJson(Map.of("error", detail, "status", ex.getStatusCode().value()))
            );
        } catch (Exception ex) {
            log.warn("Tool {} execution error: {}", name, ex.getMessage());
            return ToolExecutionOutcome.failure(
                    name,
                    "Không thể thực thi công cụ " + name,
                    toJson(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Unexpected error"))
            );
        }
    }

    private ToolExecutionOutcome executeResolveLandmark(Map<String, Object> args) {
        String placeName = ToolArgumentParser.stringArg(args, "placeName");
        if (placeName == null) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK,
                    "Thiếu tên địa danh cần tra cứu",
                    toJson(Map.of("error", "placeName is required"))
            );
        }

        List<HanoiLandmarkDirectory.Landmark> matches = landmarkDirectory.searchMatches(placeName, 3);
        if (matches.isEmpty()) {
            Optional<HanoiOsmPlaceClient.OsmPlace> osmMatch = osmPlaceClient.geocodeHanoiPlace(placeName);
            if (osmMatch.isPresent()) {
                HanoiOsmPlaceClient.OsmPlace place = osmMatch.get();
                Map<String, Object> bestMap = Map.of(
                        "name", place.name(),
                        "district", place.displayAddress(),
                        "latitude", place.location().latitude(),
                        "longitude", place.location().longitude(),
                        "source", "OSM_NOMINATIM"
                );
                return ToolExecutionOutcome.success(
                        ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK,
                        "Đã xác định tọa độ " + place.name() + " (Hà Nội)",
                        toJson(Map.of("found", true, "bestMatch", bestMap, "candidates", List.of(bestMap))),
                        List.of()
                );
            }

            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK,
                    "Không tìm thấy địa danh '" + placeName + "' tại Hà Nội",
                    toJson(Map.of("found", false, "query", placeName))
            );
        }

        HanoiLandmarkDirectory.Landmark best = matches.getFirst();
        List<Map<String, Object>> candidates = matches.stream()
                .map(m -> Map.<String, Object>of(
                        "name", m.name(),
                        "district", m.district(),
                        "latitude", m.location().latitude(),
                        "longitude", m.location().longitude()
                ))
                .toList();

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK,
                "Đã xác định tọa độ " + best.name() + " (" + best.district() + ")",
                toJson(Map.of("found", true, "bestMatch", candidates.getFirst(), "candidates", candidates)),
                List.of()
        );
    }

    private ToolExecutionOutcome executeSearchStations(Map<String, Object> args, ToolExecutionContext context) {
        String q = ToolArgumentParser.stringArg(args, "q");
        List<String> serviceTypes = ToolArgumentParser.serviceTypesArg(args, "serviceTypes");
        List<String> currentTypes = ToolArgumentParser.currentTypesArg(args, "currentTypes");
        Double minPowerKw = ToolArgumentParser.doubleArg(args, "minPowerKw");
        Boolean openNow = ToolArgumentParser.booleanArg(args, "openNow");
        Integer requestedSize = ToolArgumentParser.intArg(args, "size");
        int size = requestedSize == null ? 6 : Math.clamp(requestedSize, 1, 10);

        JsonNode response = chargingClient.searchStations(
                q, serviceTypes, currentTypes, minPowerKw, openNow, null, size, "maxPowerKw,desc", context.traceId()
        );

        JsonNode items = response.path("items");
        int totalElements = response.path("page").path("totalElements").asInt(items.size());
        List<Map<String, Object>> compactStations = extractCompactStations(items, 6);

        List<MapAction> actions = new ArrayList<>();
        if (!compactStations.isEmpty()) {
            actions.add(buildHighlightStationsAction(
                    compactStations,
                    "SEARCH_RESULTS",
                    q != null ? "Các trạm sạc khớp \"" + q + "\"" : "Các trạm sạc EVRoute AI gợi ý",
                    "Hiển thị nổi bật " + compactStations.size() + " trạm sạc trên bản đồ",
                    false
            ));
        }

        Map<String, Object> filterPatch = buildFilterPatch(q, serviceTypes, currentTypes, minPowerKw, openNow);
        if (!filterPatch.isEmpty()) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("filters", filterPatch);
            if (!compactStations.isEmpty()) {
                Object firstLocation = compactStations.getFirst().get("location");
                if (firstLocation != null) {
                    payload.put("focusPoint", firstLocation);
                }
            }
            actions.add(new MapAction(
                    MapActionType.APPLY_STATION_FILTERS,
                    "Áp dụng bộ lọc trạm sạc lên bản đồ (" + totalElements + " trạm)",
                    payload
            ));
        }

        if (compactStations.size() == 1) {
            actions.add(buildFocusAction(compactStations.getFirst()));
        }

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_SEARCH_STATIONS,
                "Đã tìm thấy " + totalElements + " trạm phù hợp",
                toJson(Map.of("totalElements", totalElements, "stations", compactStations)),
                actions
        );
    }

    private ToolExecutionOutcome executeFindNearbyStations(Map<String, Object> args, ToolExecutionContext context) {
        Optional<GeoPoint> centerOpt = ToolArgumentParser.resolvePoint(
                args, "latitude", "longitude", context.clientContext(), true
        );
        if (centerOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_FIND_NEARBY_STATIONS,
                    "Chưa xác định được tọa độ trung tâm",
                    toJson(Map.of("error", "Cần vị trí hiện tại hoặc địa danh cụ thể ở Hà Nội."))
            );
        }

        GeoPoint center = centerOpt.get();
        Integer radiusArg = ToolArgumentParser.intArg(args, "radiusMeters");
        int radiusMeters = radiusArg == null ? 5000 : Math.clamp(radiusArg, 500, 30_000);
        List<String> serviceTypes = ToolArgumentParser.serviceTypesArg(args, "serviceTypes");
        List<String> currentTypes = ToolArgumentParser.currentTypesArg(args, "currentTypes");
        Double minPowerKw = ToolArgumentParser.doubleArg(args, "minPowerKw");
        Boolean openNow = ToolArgumentParser.booleanArg(args, "openNow");
        Integer sizeArg = ToolArgumentParser.intArg(args, "size");
        int size = sizeArg == null ? 6 : Math.clamp(sizeArg, 1, 10);

        JsonNode response = chargingClient.findNearbyStations(
                center.latitude(), center.longitude(), radiusMeters,
                serviceTypes, currentTypes, minPowerKw, openNow, size, context.traceId()
        );

        JsonNode items = response.path("items");
        List<Map<String, Object>> compactStations = extractCompactStations(items, 6);

        List<MapAction> actions = new ArrayList<>();
        Map<String, Object> filterPatch = buildFilterPatch(null, serviceTypes, currentTypes, minPowerKw, openNow);
        if (!compactStations.isEmpty()) {
            actions.add(buildHighlightStationsAction(
                    compactStations,
                    "NEARBY_STATIONS",
                    "Trạm sạc gần khu vực đã chọn",
                    "Hiển thị nổi bật " + compactStations.size() + " trạm gần đây trên bản đồ",
                    false
            ));
        }
        if (compactStations.size() == 1) {
            actions.add(buildFocusAction(compactStations.getFirst()));
        }
        if (!filterPatch.isEmpty()) {
            actions.add(new MapAction(
                    MapActionType.APPLY_STATION_FILTERS,
                    "Lọc trạm gần khu vực này trên bản đồ",
                    Map.of(
                            "filters", filterPatch,
                            "focusPoint", toGeoMap(center)
                    )
            ));
        }

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_FIND_NEARBY_STATIONS,
                "Đã tìm " + compactStations.size() + " trạm trong bán kính " + formatKm(radiusMeters),
                toJson(Map.of(
                        "center", toGeoMap(center),
                        "radiusMeters", radiusMeters,
                        "stations", compactStations
                )),
                actions
        );
    }

    private ToolExecutionOutcome executeGetStationDetail(Map<String, Object> args, ToolExecutionContext context) {
        Optional<UUID> stationIdOpt = ToolArgumentParser.uuidArg(args, "stationId");
        if (stationIdOpt.isEmpty() && context.clientContext() != null
                && context.clientContext().selectedStationId() != null) {
            stationIdOpt = Optional.of(context.clientContext().selectedStationId());
        }
        if (stationIdOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_GET_STATION_DETAIL,
                    "Thiếu mã trạm sạc để xem chi tiết",
                    toJson(Map.of("error", "Cần stationId hợp lệ hoặc chọn trước một trạm trên bản đồ."))
            );
        }

        UUID stationId = stationIdOpt.get();
        JsonNode detail = chargingClient.getStationDetail(stationId, context.traceId());
        JsonNode availability = fetchAvailabilitySafely(stationId, context.traceId());

        Map<String, Object> summaryPayload = new LinkedHashMap<>();
        summaryPayload.put("id", detail.path("id").asString(stationId.toString()));
        summaryPayload.put("name", detail.path("name").asString(""));
        summaryPayload.put("address", detail.path("address").asString(""));
        summaryPayload.put("status", detail.path("status").asString("UNKNOWN"));
        summaryPayload.put("openingStatus", detail.path("openingStatus").asString("UNKNOWN"));
        summaryPayload.put("location", toMapSafe(detail.path("location")));
        summaryPayload.put("services", detail.path("services"));
        if (availability != null) {
            summaryPayload.put("availability", availability);
        }

        List<MapAction> actions = new ArrayList<>();
        JsonNode locNode = detail.path("location");
        if (locNode.hasNonNull("latitude") && locNode.hasNonNull("longitude")) {
            actions.add(new MapAction(
                    MapActionType.FOCUS_STATION,
                    "Xem trạm " + detail.path("name").asString("đã chọn") + " trên bản đồ",
                    Map.of(
                            "stationId", stationId.toString(),
                            "stationName", detail.path("name").asString(""),
                            "location", Map.of(
                                    "latitude", locNode.path("latitude").asDouble(),
                                    "longitude", locNode.path("longitude").asDouble()
                            ),
                            "openPreview", true
                    )
            ));
        }

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_GET_STATION_DETAIL,
                "Đã tra cứu chi tiết và khả dụng của trạm " + detail.path("name").asString(""),
                toJson(summaryPayload),
                actions
        );
    }

    private ToolExecutionOutcome executePointToPoint(Map<String, Object> args, ToolExecutionContext context) {
        Optional<GeoPoint> originOpt = ToolArgumentParser.resolvePoint(
                args, "originLatitude", "originLongitude", context.clientContext(), true
        );
        Optional<GeoPoint> destOpt = ToolArgumentParser.resolvePoint(
                args, "destinationLatitude", "destinationLongitude", context.clientContext(), false
        );
        if (originOpt.isEmpty() || destOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_ROUTE_POINT_TO_POINT,
                    "Thiếu tọa độ điểm đi hoặc điểm đến",
                    toJson(Map.of("error", "Cần đủ tọa độ điểm xuất phát và điểm đến."))
            );
        }

        GeoPoint origin = originOpt.get();
        GeoPoint destination = destOpt.get();
        String vehicleProfile = ToolArgumentParser.vehicleProfileArg(args, "vehicleProfile");
        String objective = ToolArgumentParser.objectiveArg(args, "objective");

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("origin", toGeoMap(origin));
        reqBody.put("destination", toGeoMap(destination));
        reqBody.put("vehicleProfile", vehicleProfile);
        reqBody.put("objective", objective);
        reqBody.put("includeGeometry", true);
        reqBody.put("includeSteps", true);

        JsonNode fullResponse = routingClient.calculatePointToPointRoute(reqBody, context.traceId());
        JsonNode summary = fullResponse.path("summary");
        double distanceMeters = summary.path("distanceMeters").asDouble(0);
        double durationSeconds = summary.path("durationSeconds").asDouble(0);

        Map<String, Object> llmSummary = Map.of(
                "vehicleProfile", fullResponse.path("vehicleProfile").asString(vehicleProfile),
                "objective", fullResponse.path("objective").asString(objective),
                "distanceMeters", Math.round(distanceMeters),
                "distanceKm", roundOneDecimal(distanceMeters / 1000.0),
                "durationSeconds", Math.round(durationSeconds),
                "durationMinutes", Math.max(1, Math.round(durationSeconds / 60.0))
        );

        String originLabel = ToolArgumentParser.stringArg(args, "originLabel");
        String destLabel = ToolArgumentParser.stringArg(args, "destinationLabel");
        Map<String, Object> actionPayload = new LinkedHashMap<>();
        actionPayload.put("origin", toGeoMap(origin));
        actionPayload.put("originLabel", originLabel != null ? originLabel : "Điểm xuất phát");
        actionPayload.put("destination", toGeoMap(destination));
        actionPayload.put("destinationLabel", destLabel != null ? destLabel : "Điểm đến");
        actionPayload.put("vehicleProfile", vehicleProfile);
        actionPayload.put("objective", objective);
        actionPayload.put("routeResult", toMapSafe(fullResponse));

        MapAction action = new MapAction(
                MapActionType.SHOW_POINT_TO_POINT_ROUTE,
                "Hiển thị tuyến đường (" + formatKm(distanceMeters) + " • " + formatMin(durationSeconds) + ")",
                actionPayload
        );

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_ROUTE_POINT_TO_POINT,
                "Đã tính tuyến đường " + formatKm(distanceMeters) + " (" + formatMin(durationSeconds) + ")",
                toJson(llmSummary),
                List.of(action)
        );
    }

    private ToolExecutionOutcome executeFindBestStation(Map<String, Object> args, ToolExecutionContext context) {
        Optional<GeoPoint> originOpt = ToolArgumentParser.resolvePoint(
                args, "originLatitude", "originLongitude", context.clientContext(), true
        );
        if (originOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_FIND_BEST_STATION,
                    "Chưa có điểm xuất phát để tìm trạm tối ưu",
                    toJson(Map.of("error", "Cần vị trí hiện tại hoặc tọa độ điểm xuất phát."))
            );
        }

        GeoPoint origin = originOpt.get();
        String vehicleProfile = ToolArgumentParser.vehicleProfileArg(args, "vehicleProfile");
        String routeObjective = ToolArgumentParser.objectiveArg(args, "routeObjective");
        String priorityPreset = ToolArgumentParser.priorityPresetArg(args, "priorityPreset");
        Integer radiusArg = ToolArgumentParser.intArg(args, "searchRadiusMeters");
        int searchRadiusMeters = radiusArg == null ? 10_000 : Math.clamp(radiusArg, 500, 50_000);
        Integer limitArg = ToolArgumentParser.intArg(args, "limit");
        int limit = limitArg == null ? 5 : Math.clamp(limitArg, 1, 5);

        List<String> serviceTypes = ToolArgumentParser.serviceTypesArg(args, "serviceTypes");
        List<String> currentTypes = ToolArgumentParser.currentTypesArg(args, "currentTypes");
        Double minPowerKw = ToolArgumentParser.doubleArg(args, "minPowerKw");
        Boolean openNowArg = ToolArgumentParser.booleanArg(args, "openNow");
        boolean openNow = openNowArg == null || openNowArg;
        Boolean requireAvailability = ToolArgumentParser.booleanArg(args, "requireKnownAvailability");

        Map<String, Object> filters = new LinkedHashMap<>();
        if (!serviceTypes.isEmpty()) {
            filters.put("serviceTypes", serviceTypes);
        }
        if (!currentTypes.isEmpty()) {
            filters.put("currentTypes", currentTypes);
        }
        if (minPowerKw != null && minPowerKw > 0) {
            filters.put("minPowerKw", minPowerKw);
        }
        filters.put("openNow", openNow);
        filters.put("includeUnknownOpeningHours", true);
        if (Boolean.TRUE.equals(requireAvailability)) {
            filters.put("requireKnownAvailability", true);
        }

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("origin", toGeoMap(origin));
        reqBody.put("vehicleProfile", vehicleProfile);
        reqBody.put("routeObjective", routeObjective);
        reqBody.put("searchRadiusMeters", searchRadiusMeters);
        reqBody.put("limit", limit);
        reqBody.put("includeGeometry", true);
        reqBody.put("filters", filters);
        reqBody.put("ranking", Map.of("priorityPreset", priorityPreset));

        JsonNode fullResponse = routingClient.findBestChargingStation(reqBody, context.traceId());
        JsonNode recs = fullResponse.path("recommendations");
        List<Map<String, Object>> compactRecs = new ArrayList<>();
        if (recs.isArray()) {
            for (JsonNode rec : recs) {
                JsonNode st = rec.path("station");
                JsonNode rt = rec.path("route");
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("rank", rec.path("rank").asInt());
                item.put("totalScore", roundTwoDecimals(rec.path("totalScore").asDouble()));
                item.put("stationId", st.path("stationId").asString(""));
                item.put("name", st.path("name").asString(""));
                item.put("address", st.path("address").asString(""));
                item.put("serviceTypes", st.path("serviceTypes"));
                item.put("maximumPowerKw", st.hasNonNull("maximumPowerKw") ? st.get("maximumPowerKw").asDouble() : null);
                item.put("effectivePriceAmount", st.hasNonNull("effectivePriceAmount")
                        ? st.get("effectivePriceAmount").asDouble() : null);
                item.put("effectivePriceType", st.hasNonNull("effectivePriceType")
                        ? st.get("effectivePriceType").asString() : null);
                item.put("openingStatus", st.path("openingStatus").asString("UNKNOWN"));
                item.put("availabilityState", st.path("availabilityState").asString("UNKNOWN"));
                item.put("totalAvailablePorts", st.hasNonNull("totalAvailablePorts")
                        ? st.get("totalAvailablePorts").asInt() : null);
                item.put("distanceKm", roundOneDecimal(rt.path("distanceMeters").asDouble() / 1000.0));
                item.put("durationMinutes", Math.max(1, Math.round(rt.path("durationSeconds").asDouble() / 60.0)));
                compactRecs.add(item);
            }
        }

        String originLabel = ToolArgumentParser.stringArg(args, "originLabel");
        Map<String, Object> actionPayload = new LinkedHashMap<>();
        actionPayload.put("origin", toGeoMap(origin));
        actionPayload.put("originLabel", originLabel != null ? originLabel : "Điểm xuất phát");
        actionPayload.put("vehicleProfile", vehicleProfile);
        actionPayload.put("routeObjective", routeObjective);
        actionPayload.put("searchRadiusMeters", searchRadiusMeters);
        actionPayload.put("priorityPreset", priorityPreset);
        actionPayload.put("bestStationResult", toMapSafe(fullResponse));

        MapAction action = new MapAction(
                MapActionType.SHOW_BEST_STATIONS,
                "Hiển thị Top " + compactRecs.size() + " trạm sạc tối ưu trên bản đồ",
                actionPayload
        );

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_FIND_BEST_STATION,
                "Đã xếp hạng " + compactRecs.size() + " trạm sạc tối ưu bằng pgRouting",
                toJson(Map.of(
                        "evaluatedCandidateCount", fullResponse.path("evaluatedCandidateCount").asInt(0),
                        "priorityPreset", priorityPreset,
                        "recommendations", compactRecs
                )),
                List.of(action)
        );
    }

    private ToolExecutionOutcome executePlanEvTrip(Map<String, Object> args, ToolExecutionContext context) {
        Optional<GeoPoint> originOpt = ToolArgumentParser.resolvePoint(
                args, "originLatitude", "originLongitude", context.clientContext(), true
        );
        Optional<GeoPoint> destOpt = ToolArgumentParser.resolvePoint(
                args, "destinationLatitude", "destinationLongitude", context.clientContext(), false
        );
        Double batteryKwh = ToolArgumentParser.doubleArg(args, "batteryCapacityKwh");
        Double currentSoc = ToolArgumentParser.doubleArg(args, "currentSocPercent");
        Double consumption = ToolArgumentParser.doubleArg(args, "consumptionKwhPer100Km");

        if (originOpt.isEmpty() || destOpt.isEmpty()
                || batteryKwh == null || currentSoc == null || consumption == null) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_PLAN_EV_TRIP,
                    "Thiếu thông số điểm đi/đến hoặc thông số pin xe",
                    toJson(Map.of("error", "Cần đủ điểm đi, điểm đến, dung lượng pin, % pin hiện tại và mức tiêu hao."))
            );
        }

        GeoPoint origin = originOpt.get();
        GeoPoint destination = destOpt.get();
        String vehicleProfile = ToolArgumentParser.vehicleProfileArg(args, "vehicleProfile");
        String routeObjective = ToolArgumentParser.objectiveArg(args, "routeObjective");
        String priorityPreset = ToolArgumentParser.priorityPresetArg(args, "priorityPreset");

        Double minArrival = ToolArgumentParser.doubleArg(args, "minArrivalSocPercent");
        Double targetCharge = ToolArgumentParser.doubleArg(args, "targetChargeSocPercent");
        Double maxChargeKw = ToolArgumentParser.doubleArg(args, "maxVehicleChargePowerKw");

        Map<String, Object> vehicleEnergy = new LinkedHashMap<>();
        vehicleEnergy.put("batteryCapacityKwh", Math.clamp(batteryKwh, 0.5, 250.0));
        vehicleEnergy.put("currentSocPercent", Math.clamp(currentSoc, 1.0, 100.0));
        vehicleEnergy.put("minArrivalSocPercent", minArrival == null ? 15.0 : Math.clamp(minArrival, 5.0, 80.0));
        vehicleEnergy.put("targetChargeSocPercent", targetCharge == null ? 80.0 : Math.clamp(targetCharge, 20.0, 100.0));
        vehicleEnergy.put("consumptionKwhPer100Km", Math.clamp(consumption, 0.5, 100.0));
        if (maxChargeKw != null && maxChargeKw > 0) {
            vehicleEnergy.put("maxVehicleChargePowerKw", maxChargeKw);
        }

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("origin", toGeoMap(origin));
        reqBody.put("destination", toGeoMap(destination));
        reqBody.put("vehicleProfile", vehicleProfile);
        reqBody.put("routeObjective", routeObjective);
        reqBody.put("vehicleEnergy", vehicleEnergy);
        reqBody.put("includeGeometry", true);
        reqBody.put("ranking", Map.of("priorityPreset", priorityPreset));

        JsonNode fullResponse = routingClient.planEvTrip(reqBody, context.traceId());
        Map<String, Object> llmSummary = buildTripPlanLlmSummary(fullResponse);
        boolean chargingRequired = fullResponse.path("chargingRequired").asBoolean(false);
        double totalDistanceMeters = fullResponse.path("totalDistanceMeters").asDouble(0);
        int stopCount = fullResponse.path("chargingStops").isArray() ? fullResponse.path("chargingStops").size() : 0;

        String originLabel = ToolArgumentParser.stringArg(args, "originLabel");
        String destLabel = ToolArgumentParser.stringArg(args, "destinationLabel");
        Map<String, Object> actionPayload = new LinkedHashMap<>();
        actionPayload.put("origin", toGeoMap(origin));
        actionPayload.put("originLabel", originLabel != null ? originLabel : "Điểm xuất phát");
        actionPayload.put("destination", toGeoMap(destination));
        actionPayload.put("destinationLabel", destLabel != null ? destLabel : "Điểm đến");
        actionPayload.put("vehicleProfile", vehicleProfile);
        actionPayload.put("routeObjective", routeObjective);
        actionPayload.put("vehicleEnergy", vehicleEnergy);
        actionPayload.put("tripPlanResult", toMapSafe(fullResponse));

        String stopLabel = chargingRequired
                ? stopCount + " điểm dừng sạc"
                : "đi thẳng không cần sạc";
        MapAction action = new MapAction(
                MapActionType.SHOW_EV_TRIP_PLAN,
                "Hiển thị kế hoạch hành trình (" + formatKm(totalDistanceMeters) + " • " + stopLabel + ")",
                actionPayload
        );

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_PLAN_EV_TRIP,
                "Đã lập kế hoạch hành trình " + formatKm(totalDistanceMeters) + " (" + stopLabel + ")",
                toJson(llmSummary),
                List.of(action)
        );
    }

    private ToolExecutionOutcome executePlanTripViaStation(Map<String, Object> args, ToolExecutionContext context) {
        ClientMapContext clientCtx = context.clientContext();
        ActiveRouteContext activeRoute = clientCtx != null ? clientCtx.activeRoute() : null;

        List<UUID> viaStationIds = resolveViaStationIds(args, clientCtx);
        if (viaStationIds.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_PLAN_TRIP_VIA_STATION,
                    "Chưa xác định được trạm trung gian cần ghé",
                    toJson(Map.of(
                            "error",
                            "Cần viaStationIds / viaStationId (UUID) hoặc stationIndex (1, 2...) từ danh sách trạm vừa gợi ý."
                    ))
            );
        }

        Optional<GeoPoint> originOpt = resolveRouteOrigin(args, clientCtx, activeRoute);
        Optional<GeoPoint> destOpt = resolveRouteDestination(args, activeRoute);
        if (originOpt.isEmpty() || destOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_PLAN_TRIP_VIA_STATION,
                    "Thiếu tọa độ điểm xuất phát hoặc điểm đích",
                    toJson(Map.of("error", "Cần đủ điểm xuất phát và điểm đích (hoặc mở sẵn một tuyến trên bản đồ)."))
            );
        }

        String vehicleProfile = resolveVehicleProfile(args, activeRoute);
        String routeObjective = resolveObjective(args, activeRoute);

        Double batteryKwh = ToolArgumentParser.doubleArg(args, "batteryCapacityKwh");
        if (batteryKwh == null && activeRoute != null) {
            batteryKwh = activeRoute.batteryCapacityKwh();
        }
        if (batteryKwh == null) {
            batteryKwh = "MOTORCYCLE".equals(vehicleProfile) ? DEFAULT_MOTO_BATTERY_KWH : DEFAULT_CAR_BATTERY_KWH;
        }

        Double currentSoc = ToolArgumentParser.doubleArg(args, "currentSocPercent");
        if (currentSoc == null && activeRoute != null) {
            currentSoc = activeRoute.currentSocPercent();
        }
        if (currentSoc == null) {
            currentSoc = 50.0;
        }

        Double consumption = ToolArgumentParser.doubleArg(args, "consumptionKwhPer100Km");
        if (consumption == null && activeRoute != null) {
            consumption = activeRoute.consumptionKwhPer100Km();
        }
        if (consumption == null) {
            consumption = "MOTORCYCLE".equals(vehicleProfile)
                    ? DEFAULT_MOTO_CONSUMPTION_KWH_100KM
                    : DEFAULT_CAR_CONSUMPTION_KWH_100KM;
        }

        Double minArrival = ToolArgumentParser.doubleArg(args, "minArrivalSocPercent");
        if (minArrival == null && activeRoute != null) {
            minArrival = activeRoute.minArrivalSocPercent();
        }
        Double targetCharge = ToolArgumentParser.doubleArg(args, "targetChargeSocPercent");
        if (targetCharge == null && activeRoute != null) {
            targetCharge = activeRoute.targetChargeSocPercent();
        }
        Double maxChargeKw = ToolArgumentParser.doubleArg(args, "maxVehicleChargePowerKw");
        if (maxChargeKw == null && activeRoute != null) {
            maxChargeKw = activeRoute.maxVehicleChargePowerKw();
        }

        Map<String, Object> vehicleEnergy = new LinkedHashMap<>();
        vehicleEnergy.put("batteryCapacityKwh", Math.clamp(batteryKwh, 0.5, 250.0));
        vehicleEnergy.put("currentSocPercent", Math.clamp(currentSoc, 1.0, 100.0));
        vehicleEnergy.put("minArrivalSocPercent", minArrival == null ? 15.0 : Math.clamp(minArrival, 5.0, 80.0));
        vehicleEnergy.put("targetChargeSocPercent", targetCharge == null ? 80.0 : Math.clamp(targetCharge, 20.0, 100.0));
        vehicleEnergy.put("consumptionKwhPer100Km", Math.clamp(consumption, 0.5, 100.0));
        if (maxChargeKw != null && maxChargeKw > 0) {
            vehicleEnergy.put("maxVehicleChargePowerKw", maxChargeKw);
        }

        GeoPoint origin = originOpt.get();
        GeoPoint destination = destOpt.get();
        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("origin", toGeoMap(origin));
        reqBody.put("destination", toGeoMap(destination));
        reqBody.put("vehicleProfile", vehicleProfile);
        reqBody.put("routeObjective", routeObjective);
        reqBody.put("vehicleEnergy", vehicleEnergy);
        reqBody.put("includeGeometry", true);
        reqBody.put("viaStationIds", viaStationIds.stream().map(UUID::toString).toList());

        JsonNode fullResponse = routingClient.planEvTrip(reqBody, context.traceId());
        Map<String, Object> llmSummary = buildTripPlanLlmSummary(fullResponse);
        boolean feasible = fullResponse.path("feasible").asBoolean(true);
        double totalDistanceMeters = fullResponse.path("totalDistanceMeters").asDouble(0);

        String originLabel = ToolArgumentParser.stringArg(args, "originLabel");
        if (originLabel == null && activeRoute != null) {
            originLabel = activeRoute.originLabel();
        }
        String destLabel = ToolArgumentParser.stringArg(args, "destinationLabel");
        if (destLabel == null && activeRoute != null) {
            destLabel = activeRoute.destinationLabel();
        }

        Map<String, Object> actionPayload = new LinkedHashMap<>();
        actionPayload.put("origin", toGeoMap(origin));
        actionPayload.put("originLabel", originLabel != null ? originLabel : "Điểm xuất phát");
        actionPayload.put("destination", toGeoMap(destination));
        actionPayload.put("destinationLabel", destLabel != null ? destLabel : "Điểm đến");
        actionPayload.put("vehicleProfile", vehicleProfile);
        actionPayload.put("routeObjective", routeObjective);
        actionPayload.put("vehicleEnergy", vehicleEnergy);
        actionPayload.put("tripPlanResult", toMapSafe(fullResponse));

        String feasibilityBadge = feasible ? "khả thi" : "cảnh báo thiếu pin";
        MapAction action = new MapAction(
                MapActionType.SHOW_EV_TRIP_PLAN,
                "Hiển thị tuyến qua trạm đã chọn (" + formatKm(totalDistanceMeters) + " • " + feasibilityBadge + ")",
                actionPayload
        );

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_PLAN_TRIP_VIA_STATION,
                "Đã kiểm tra tuyến qua trạm: " + formatKm(totalDistanceMeters) + " (" + feasibilityBadge + ")",
                toJson(llmSummary),
                List.of(action)
        );
    }

    private ToolExecutionOutcome executeFindStationsAlongRoute(Map<String, Object> args, ToolExecutionContext context) {
        ClientMapContext clientCtx = context.clientContext();
        ActiveRouteContext activeRoute = clientCtx != null ? clientCtx.activeRoute() : null;

        Optional<GeoPoint> originOpt = resolveRouteOrigin(args, clientCtx, activeRoute);
        Optional<GeoPoint> destOpt = resolveRouteDestination(args, activeRoute);
        if (originOpt.isEmpty() || destOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_FIND_STATIONS_ALONG_ROUTE,
                    "Thiếu tọa độ tuyến đường để tìm trạm dọc hành lang",
                    toJson(Map.of("error", "Cần điểm xuất phát và điểm đến (hoặc mở sẵn một tuyến trên bản đồ)."))
            );
        }

        String vehicleProfile = resolveVehicleProfile(args, activeRoute);
        String routeObjective = resolveObjective(args, activeRoute);
        Integer bufferArg = ToolArgumentParser.intArg(args, "corridorBufferMeters");
        int corridorBufferMeters = bufferArg == null ? 2500 : Math.clamp(bufferArg, 300, 15_000);
        Integer maxDetourArg = ToolArgumentParser.intArg(args, "maxDetourMeters");
        Integer limitArg = ToolArgumentParser.intArg(args, "limit");
        int limit = limitArg == null ? 6 : Math.clamp(limitArg, 1, 10);

        List<String> serviceTypes = ToolArgumentParser.serviceTypesArg(args, "serviceTypes");
        List<String> currentTypes = ToolArgumentParser.currentTypesArg(args, "currentTypes");
        Double minPowerKw = ToolArgumentParser.doubleArg(args, "minPowerKw");
        Boolean openNowArg = ToolArgumentParser.booleanArg(args, "openNow");
        boolean openNow = openNowArg == null || openNowArg;

        Map<String, Object> filters = new LinkedHashMap<>();
        if (!serviceTypes.isEmpty()) {
            filters.put("serviceTypes", serviceTypes);
        }
        if (!currentTypes.isEmpty()) {
            filters.put("currentTypes", currentTypes);
        }
        if (minPowerKw != null && minPowerKw > 0) {
            filters.put("minPowerKw", minPowerKw);
        }
        filters.put("openNow", openNow);
        filters.put("includeUnknownOpeningHours", true);

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("origin", toGeoMap(originOpt.get()));
        reqBody.put("destination", toGeoMap(destOpt.get()));
        reqBody.put("vehicleProfile", vehicleProfile);
        reqBody.put("routeObjective", routeObjective);
        reqBody.put("corridorBufferMeters", corridorBufferMeters);
        if (maxDetourArg != null && maxDetourArg >= 100) {
            reqBody.put("maxDetourMeters", Math.clamp(maxDetourArg, 100, 30_000));
        }
        reqBody.put("limit", limit);
        reqBody.put("includeBaseRouteGeometry", false);
        reqBody.put("filters", filters);

        JsonNode fullResponse = routingClient.findCorridorStations(reqBody, context.traceId());
        JsonNode stationsNode = fullResponse.path("stations");
        List<Map<String, Object>> compactList = new ArrayList<>();
        List<Map<String, Object>> highlightList = new ArrayList<>();

        if (stationsNode.isArray()) {
            for (JsonNode item : stationsNode) {
                JsonNode st = item.path("station");
                double detourKm = roundOneDecimal(item.path("detourDistanceMeters").asDouble(0) / 1000.0);
                long detourMin = Math.round(item.path("detourDurationSeconds").asDouble(0) / 60.0);

                Map<String, Object> compact = new LinkedHashMap<>();
                compact.put("rank", item.path("rank").asInt());
                compact.put("stationId", st.path("stationId").asString(""));
                compact.put("name", st.path("name").asString(""));
                compact.put("address", st.path("address").asString(""));
                compact.put("serviceTypes", st.path("serviceTypes"));
                compact.put("maximumPowerKw", st.hasNonNull("maximumPowerKw") ? st.get("maximumPowerKw").asDouble() : null);
                compact.put("effectivePriceAmount", st.hasNonNull("effectivePriceAmount")
                        ? st.get("effectivePriceAmount").asDouble() : null);
                compact.put("openingStatus", st.path("openingStatus").asString("UNKNOWN"));
                compact.put("availabilityState", st.path("availabilityState").asString("UNKNOWN"));
                compact.put("totalAvailablePorts", st.hasNonNull("totalAvailablePorts")
                        ? st.get("totalAvailablePorts").asInt() : null);
                compact.put("distanceFromOriginKm", roundOneDecimal(item.path("distanceFromOriginMeters").asDouble(0) / 1000.0));
                compact.put("detourKm", detourKm);
                compact.put("detourMinutes", detourMin);
                compactList.add(compact);

                Map<String, Object> hl = new LinkedHashMap<>();
                hl.put("id", st.path("stationId").asString(""));
                hl.put("name", st.path("name").asString(""));
                hl.put("address", st.path("address").asString(""));
                hl.put("location", toMapSafe(st.path("location")));
                hl.put("maximumPowerKw", st.hasNonNull("maximumPowerKw") ? st.get("maximumPowerKw").asDouble() : null);
                hl.put("openingStatus", st.path("openingStatus").asString("UNKNOWN"));
                hl.put("availabilityState", st.path("availabilityState").asString("UNKNOWN"));
                hl.put("totalAvailablePorts", st.hasNonNull("totalAvailablePorts")
                        ? st.get("totalAvailablePorts").asInt() : null);
                hl.put("badgeText", "+" + detourKm + " km lệch tuyến");
                highlightList.add(hl);
            }
        }

        List<MapAction> actions = new ArrayList<>();
        if (!highlightList.isEmpty()) {
            actions.add(buildHighlightStationsAction(
                    highlightList,
                    "CORRIDOR_STATIONS",
                    "Trạm sạc dọc hành trình (độ lệch nhỏ nhất)",
                    "Hiển thị nổi bật " + highlightList.size() + " trạm sạc dọc tuyến trên bản đồ",
                    false
            ));
        }

        JsonNode baseSummary = fullResponse.path("baseRouteSummary");
        Map<String, Object> llmPayload = new LinkedHashMap<>();
        llmPayload.put("baseRouteDistanceKm", roundOneDecimal(baseSummary.path("distanceMeters").asDouble(0) / 1000.0));
        llmPayload.put("baseRouteDurationMinutes", Math.max(1, Math.round(baseSummary.path("durationSeconds").asDouble(0) / 60.0)));
        llmPayload.put("evaluatedCandidateCount", fullResponse.path("evaluatedCandidateCount").asInt(0));
        llmPayload.put("stations", compactList);

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_FIND_STATIONS_ALONG_ROUTE,
                "Đã tìm " + compactList.size() + " trạm sạc dọc tuyến bằng pgRouting",
                toJson(llmPayload),
                actions
        );
    }

    private ToolExecutionOutcome executeFindStationsNearAmenity(Map<String, Object> args, ToolExecutionContext context) {
        Optional<GeoPoint> centerOpt = ToolArgumentParser.resolvePoint(
                args, "latitude", "longitude", context.clientContext(), true
        );
        if (centerOpt.isEmpty()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_FIND_STATIONS_NEAR_AMENITY,
                    "Chưa xác định được khu vực tìm kiếm",
                    toJson(Map.of("error", "Cần vị trí hiện tại hoặc địa danh cụ thể ở Hà Nội."))
            );
        }

        GeoPoint center = centerOpt.get();
        String amenityCategory = ToolArgumentParser.amenityCategoryArg(args, "amenityCategory");
        Integer radiusArg = ToolArgumentParser.intArg(args, "radiusMeters");
        int radiusMeters = radiusArg == null ? 4000 : Math.clamp(radiusArg, 500, 10_000);
        Integer walkArg = ToolArgumentParser.intArg(args, "maxWalkMeters");
        int maxWalkMeters = walkArg == null ? 350 : Math.clamp(walkArg, 100, 1000);
        Integer limitArg = ToolArgumentParser.intArg(args, "limit");
        int limit = limitArg == null ? 6 : Math.clamp(limitArg, 1, 8);

        List<String> serviceTypes = ToolArgumentParser.serviceTypesArg(args, "serviceTypes");
        List<String> currentTypes = ToolArgumentParser.currentTypesArg(args, "currentTypes");
        Double minPowerKw = ToolArgumentParser.doubleArg(args, "minPowerKw");
        Boolean openNow = ToolArgumentParser.booleanArg(args, "openNow");

        JsonNode nearbyResponse = chargingClient.findNearbyStations(
                center.latitude(), center.longitude(), radiusMeters,
                serviceTypes, currentTypes, minPowerKw, openNow, 15, context.traceId()
        );
        List<Map<String, Object>> candidateStations = extractCompactStations(nearbyResponse.path("items"), 15);
        List<HanoiOsmPlaceClient.OsmPlace> osmAmenities = osmPlaceClient.findNearbyAmenities(
                center, Math.min(10_000, radiusMeters + 500), amenityCategory
        );

        List<AmenityMatchedStation> matched = new ArrayList<>();
        List<String> keywords = amenityKeywords(amenityCategory);

        for (Map<String, Object> station : candidateStations) {
            GeoPoint stationPoint = extractStationGeoPoint(station.get("location"));
            List<Map<String, Object>> nearbyPoiSummaries = new ArrayList<>();
            double bestWalkMeters = Double.MAX_VALUE;

            if (stationPoint != null && !osmAmenities.isEmpty()) {
                List<Map.Entry<HanoiOsmPlaceClient.OsmPlace, Double>> withinWalk = osmAmenities.stream()
                        .map(poi -> Map.entry(poi, haversineMeters(stationPoint, poi.location())))
                        .filter(entry -> entry.getValue() <= maxWalkMeters)
                        .sorted(Comparator.comparingDouble(Map.Entry::getValue))
                        .limit(2)
                        .toList();

                for (Map.Entry<HanoiOsmPlaceClient.OsmPlace, Double> entry : withinWalk) {
                    bestWalkMeters = Math.min(bestWalkMeters, entry.getValue());
                    nearbyPoiSummaries.add(Map.of(
                            "name", entry.getKey().name(),
                            "walkMeters", Math.round(entry.getValue())
                    ));
                }
            }

            String searchable = (station.getOrDefault("name", "") + " " + station.getOrDefault("address", ""))
                    .toLowerCase(Locale.ROOT);
            boolean keywordMatched = keywords.stream().anyMatch(searchable::contains);

            if (!nearbyPoiSummaries.isEmpty() || keywordMatched) {
                Map<String, Object> enriched = new LinkedHashMap<>(station);
                enriched.put("nearbyAmenities", nearbyPoiSummaries);
                String badge = !nearbyPoiSummaries.isEmpty()
                        ? "Gần " + nearbyPoiSummaries.getFirst().get("name") + " (~" + nearbyPoiSummaries.getFirst().get("walkMeters") + "m)"
                        : "Khu vực " + amenityLabelVi(amenityCategory);
                enriched.put("badgeText", badge);
                double sortScore = !nearbyPoiSummaries.isEmpty() ? bestWalkMeters : (maxWalkMeters + 200.0);
                matched.add(new AmenityMatchedStation(enriched, sortScore));
            }
        }

        matched.sort(Comparator.comparingDouble(AmenityMatchedStation::sortScore));
        List<Map<String, Object>> topMatched = matched.stream()
                .limit(limit)
                .map(AmenityMatchedStation::station)
                .toList();

        boolean usedFallbackNearby = false;
        List<Map<String, Object>> finalStations = topMatched;
        if (finalStations.isEmpty() && !candidateStations.isEmpty()) {
            usedFallbackNearby = true;
            finalStations = candidateStations.stream().limit(Math.min(limit, 5)).toList();
        }

        String labelVi = amenityLabelVi(amenityCategory);
        List<MapAction> actions = new ArrayList<>();
        if (!finalStations.isEmpty()) {
            actions.add(buildHighlightStationsAction(
                    finalStations,
                    "NEAR_AMENITY",
                    "Trạm sạc gần " + labelVi,
                    "Hiển thị nổi bật " + finalStations.size() + " trạm gần " + labelVi + " trên bản đồ",
                    !usedFallbackNearby
            ));
        }

        Map<String, Object> llmPayload = new LinkedHashMap<>();
        llmPayload.put("amenityCategory", amenityCategory);
        llmPayload.put("amenityLabel", labelVi);
        llmPayload.put("osmPoiCountChecked", osmAmenities.size());
        llmPayload.put("matchedCount", topMatched.size());
        llmPayload.put("usedFallbackNearby", usedFallbackNearby);
        llmPayload.put("stations", finalStations);

        String traceSummary = !usedFallbackNearby
                ? "Đã tìm " + finalStations.size() + " trạm gần " + labelVi
                : "Không có dữ liệu " + labelVi + " sát trạm; gợi ý " + finalStations.size() + " trạm gần khu vực";

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_FIND_STATIONS_NEAR_AMENITY,
                traceSummary,
                toJson(llmPayload),
                actions
        );
    }

    private ToolExecutionOutcome executeGetMyVehicles(ToolExecutionContext context) {
        if (!context.isAuthenticated()) {
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_GET_MY_VEHICLES,
                    "Cần đăng nhập để xem xe đã lưu",
                    toJson(Map.of("authenticated", false, "vehicles", List.of()))
            );
        }

        AuthenticatedUser user = context.authenticatedUser();
        JsonNode vehicles = iamClient.listMyVehicles(
                user.authorizationHeader(),
                user.userId().toString(),
                user.email(),
                user.role(),
                context.traceId()
        );
        int count = vehicles.isArray() ? vehicles.size() : 0;

        return ToolExecutionOutcome.success(
                ToolDefinitionCatalog.TOOL_GET_MY_VEHICLES,
                "Đã tải " + count + " xe cá nhân đã lưu",
                toJson(Map.of("count", count, "vehicles", vehicles)),
                List.of()
        );
    }

    private JsonNode fetchAvailabilitySafely(UUID stationId, String traceId) {
        try {
            return chargingClient.getStationAvailability(stationId, traceId);
        } catch (Exception ex) {
            return null;
        }
    }

    private List<Map<String, Object>> extractCompactStations(JsonNode itemsNode, int maxItems) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (itemsNode == null || !itemsNode.isArray()) {
            return result;
        }
        int count = 0;
        for (JsonNode item : itemsNode) {
            if (count >= maxItems) {
                break;
            }
            Map<String, Object> compact = new LinkedHashMap<>();
            compact.put("id", item.path("id").asString(""));
            compact.put("name", item.path("name").asString(""));
            compact.put("address", item.path("address").asString(""));
            compact.put("status", item.path("status").asString("UNKNOWN"));
            compact.put("openingStatus", item.path("openingStatus").asString("UNKNOWN"));
            compact.put("serviceTypes", item.path("serviceTypes"));
            compact.put("maximumPowerKw",
                    item.hasNonNull("maximumPowerKw") ? item.get("maximumPowerKw").asDouble() : null);
            if (item.hasNonNull("distanceMeters")) {
                compact.put("distanceMeters", Math.round(item.get("distanceMeters").asDouble()));
            }
            if (item.hasNonNull("location")) {
                compact.put("location", toMapSafe(item.get("location")));
            }
            result.add(compact);
            count++;
        }
        return result;
    }

    private static Map<String, Object> buildFilterPatch(
            String q,
            List<String> serviceTypes,
            List<String> currentTypes,
            Double minPowerKw,
            Boolean openNow
    ) {
        Map<String, Object> patch = new LinkedHashMap<>();
        if (q != null && !q.isBlank()) {
            patch.put("q", q);
        }
        if (serviceTypes != null && !serviceTypes.isEmpty()) {
            patch.put("serviceTypes", serviceTypes);
        }
        if (currentTypes != null && !currentTypes.isEmpty()) {
            patch.put("currentTypes", currentTypes);
        }
        if (minPowerKw != null && minPowerKw > 0) {
            patch.put("minPowerKw", minPowerKw);
        }
        if (openNow != null) {
            patch.put("openNow", openNow);
        }
        return patch;
    }

    private static MapAction buildFocusAction(Map<String, Object> stationMap) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stationId", stationMap.getOrDefault("id", ""));
        payload.put("stationName", stationMap.getOrDefault("name", ""));
        if (stationMap.get("location") != null) {
            payload.put("location", stationMap.get("location"));
        }
        payload.put("openPreview", true);

        return new MapAction(
                MapActionType.FOCUS_STATION,
                "Tới trạm " + stationMap.getOrDefault("name", "") + " trên bản đồ",
                payload
        );
    }

    private Map<String, Object> toMapSafe(JsonNode node) {
        if (node == null || !node.isObject()) {
            return Map.of();
        }
        return objectMapper.convertValue(node, MAP_TYPE);
    }

    private String extractProblemDetail(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return "Upstream service returned an error";
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String detail = root.path("detail").asString("");
            if (!detail.isBlank()) {
                return detail;
            }
            return root.path("title").asString("Upstream service error");
        } catch (Exception ex) {
            return "Upstream service returned an error";
        }
    }

    private String toJson(Object value) {
        return objectMapper.writeValueAsString(value);
    }

    private static Map<String, Object> buildTripPlanLlmSummary(JsonNode fullResponse) {
        boolean feasible = fullResponse.path("feasible").asBoolean(true);
        String infeasibilityReason = fullResponse.hasNonNull("infeasibilityReason")
                ? fullResponse.get("infeasibilityReason").asString()
                : null;
        boolean chargingRequired = fullResponse.path("chargingRequired").asBoolean(false);
        double totalDistanceMeters = fullResponse.path("totalDistanceMeters").asDouble(0);
        double totalDriveSec = fullResponse.hasNonNull("totalDrivingSeconds")
                ? fullResponse.path("totalDrivingSeconds").asDouble(0)
                : fullResponse.path("totalDrivingDurationSeconds").asDouble(0);
        double totalChargeSec = fullResponse.hasNonNull("totalChargingSeconds")
                ? fullResponse.path("totalChargingSeconds").asDouble(0)
                : fullResponse.path("totalChargingDurationSeconds").asDouble(0);
        double finalSoc = fullResponse.hasNonNull("estimatedFinalArrivalSocPercent")
                ? fullResponse.path("estimatedFinalArrivalSocPercent").asDouble(0)
                : fullResponse.path("finalArrivalSocPercent").asDouble(0);

        List<Map<String, Object>> compactLegs = new ArrayList<>();
        JsonNode legsNode = fullResponse.path("legs");
        if (legsNode.isArray()) {
            for (JsonNode leg : legsNode) {
                Map<String, Object> legSummary = new LinkedHashMap<>();
                legSummary.put("legIndex", leg.path("legIndex").asInt());
                legSummary.put("fromLabel", leg.path("fromLabel").asString(""));
                legSummary.put("toLabel", leg.path("toLabel").asString(""));
                legSummary.put("distanceKm", roundOneDecimal(leg.path("distanceMeters").asDouble(0) / 1000.0));
                legSummary.put("durationMinutes", Math.max(1, Math.round(leg.path("durationSeconds").asDouble(0) / 60.0)));
                legSummary.put("departureSocPercent", roundOneDecimal(leg.path("departureSocPercent").asDouble(0)));
                legSummary.put("arrivalSocPercent", roundOneDecimal(leg.path("arrivalSocPercent").asDouble(0)));
                compactLegs.add(legSummary);
            }
        }

        List<Map<String, Object>> compactStops = new ArrayList<>();
        JsonNode stops = fullResponse.path("chargingStops");
        if (stops.isArray()) {
            for (JsonNode stop : stops) {
                JsonNode st = stop.path("station");
                double chargeSeconds = stop.hasNonNull("estimatedChargingSeconds")
                        ? stop.path("estimatedChargingSeconds").asDouble(0)
                        : stop.path("estimatedChargeDurationSeconds").asDouble(0);
                double targetSoc = stop.hasNonNull("targetSocPercent")
                        ? stop.path("targetSocPercent").asDouble(0)
                        : stop.path("departureSocPercent").asDouble(0);
                Double powerKw = stop.hasNonNull("estimatedChargePowerKw")
                        ? stop.get("estimatedChargePowerKw").asDouble()
                        : (stop.hasNonNull("effectiveChargePowerKw") ? stop.get("effectiveChargePowerKw").asDouble() : null);

                Map<String, Object> stopSummary = new LinkedHashMap<>();
                stopSummary.put("stopOrder", stop.hasNonNull("stopOrder")
                        ? stop.path("stopOrder").asInt()
                        : stop.path("stopSequence").asInt());
                stopSummary.put("stationId", st.path("stationId").asString(""));
                stopSummary.put("stationName", st.path("name").asString(""));
                stopSummary.put("address", st.path("address").asString(""));
                stopSummary.put("arrivalSocPercent", roundOneDecimal(stop.path("arrivalSocPercent").asDouble(0)));
                stopSummary.put("targetSocPercent", roundOneDecimal(targetSoc));
                stopSummary.put("estimatedChargeMinutes", chargeSeconds > 0 ? Math.max(1, Math.round(chargeSeconds / 60.0)) : 0);
                stopSummary.put("estimatedChargePowerKw", powerKw);
                stopSummary.put("detourKm", roundOneDecimal(stop.path("detourDistanceMeters").asDouble(0) / 1000.0));
                compactStops.add(stopSummary);
            }
        }

        Map<String, Object> llmSummary = new LinkedHashMap<>();
        llmSummary.put("feasible", feasible);
        if (infeasibilityReason != null) {
            llmSummary.put("infeasibilityReason", infeasibilityReason);
        }
        llmSummary.put("chargingRequired", chargingRequired);
        llmSummary.put("totalDistanceKm", roundOneDecimal(totalDistanceMeters / 1000.0));
        llmSummary.put("totalDrivingMinutes", Math.max(1, Math.round(totalDriveSec / 60.0)));
        llmSummary.put("totalChargingMinutes", Math.round(totalChargeSec / 60.0));
        llmSummary.put("finalArrivalSocPercent", roundOneDecimal(finalSoc));
        llmSummary.put("legs", compactLegs);
        llmSummary.put("chargingStops", compactStops);

        return llmSummary;
    }

    private static MapAction buildHighlightStationsAction(
            List<Map<String, Object>> sourceStations,
            String reason,
            String highlightTitle,
            String actionLabel,
            boolean filterOnlyDefault
    ) {
        List<Map<String, Object>> items = new ArrayList<>(sourceStations.size());
        int rank = 1;

        for (Map<String, Object> st : sourceStations) {
            Object rawId = st.get("stationId") != null ? st.get("stationId") : st.get("id");
            String stationId = rawId != null ? rawId.toString().trim() : "";
            if (stationId.isBlank()) {
                continue;
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rank", rank++);
            item.put("stationId", stationId);
            item.put("name", st.getOrDefault("name", ""));
            item.put("address", st.getOrDefault("address", ""));
            if (st.get("location") != null) {
                item.put("location", st.get("location"));
            }
            if (st.get("maximumPowerKw") != null) {
                item.put("maximumPowerKw", st.get("maximumPowerKw"));
            }
            if (st.get("openingStatus") != null) {
                item.put("openingStatus", st.get("openingStatus"));
            }
            if (st.get("availabilityState") != null) {
                item.put("availabilityState", st.get("availabilityState"));
            }
            if (st.get("totalAvailablePorts") != null) {
                item.put("totalAvailablePorts", st.get("totalAvailablePorts"));
            }
            if (st.get("distanceMeters") != null) {
                item.put("distanceMeters", st.get("distanceMeters"));
            }
            if (st.get("badgeText") != null) {
                item.put("badgeText", st.get("badgeText"));
            }
            items.add(item);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("reason", reason);
        payload.put("title", highlightTitle);
        payload.put("filterOnlyDefault", filterOnlyDefault);
        payload.put("stations", items);

        return new MapAction(MapActionType.HIGHLIGHT_STATIONS, actionLabel, payload);
    }

    private static List<UUID> resolveViaStationIds(Map<String, Object> args, ClientMapContext clientCtx) {
        List<UUID> directIds = ToolArgumentParser.uuidListArg(args, "viaStationIds", "viaStationId");
        if (!directIds.isEmpty()) {
            return directIds;
        }

        Integer stationIndex = ToolArgumentParser.intArg(args, "stationIndex");
        if (stationIndex != null && clientCtx != null && !clientCtx.recentStations().isEmpty()) {
            for (RecentStationReference ref : clientCtx.recentStations()) {
                if (ref.displayIndex() == stationIndex) {
                    try {
                        return List.of(UUID.fromString(ref.stationId()));
                    } catch (IllegalArgumentException ignored) {
                        // skip invalid UUID
                    }
                }
            }
        }

        if (clientCtx != null && clientCtx.selectedStationId() != null && stationIndex == null) {
            return List.of(clientCtx.selectedStationId());
        }

        return List.of();
    }

    private static Optional<GeoPoint> resolveRouteOrigin(
            Map<String, Object> args,
            ClientMapContext clientCtx,
            ActiveRouteContext activeRoute
    ) {
        Optional<GeoPoint> explicit = ToolArgumentParser.resolvePoint(
                args, "originLatitude", "originLongitude", clientCtx, false
        );
        if (explicit.isPresent()) {
            return explicit;
        }
        if (activeRoute != null && activeRoute.origin() != null) {
            return Optional.of(activeRoute.origin());
        }

        return ToolArgumentParser.resolvePoint(args, "originLatitude", "originLongitude", clientCtx, true);
    }

    private static Optional<GeoPoint> resolveRouteDestination(
            Map<String, Object> args,
            ActiveRouteContext activeRoute
    ) {
        Optional<GeoPoint> explicit = ToolArgumentParser.resolvePoint(
                args, "destinationLatitude", "destinationLongitude", null, false
        );
        if (explicit.isPresent()) {
            return explicit;
        }
        if (activeRoute != null && activeRoute.destination() != null) {
            return Optional.of(activeRoute.destination());
        }

        return Optional.empty();
    }

    private static String resolveVehicleProfile(Map<String, Object> args, ActiveRouteContext activeRoute) {
        if (ToolArgumentParser.stringArg(args, "vehicleProfile") != null) {
            return ToolArgumentParser.vehicleProfileArg(args, "vehicleProfile");
        }
        if (activeRoute != null && activeRoute.vehicleProfile() != null && !activeRoute.vehicleProfile().isBlank()) {
            return "MOTORCYCLE".equalsIgnoreCase(activeRoute.vehicleProfile()) ? "MOTORCYCLE" : "CAR";
        }

        return "CAR";
    }

    private static String resolveObjective(Map<String, Object> args, ActiveRouteContext activeRoute) {
        if (ToolArgumentParser.stringArg(args, "routeObjective") != null) {
            return ToolArgumentParser.objectiveArg(args, "routeObjective");
        }
        if (activeRoute != null && activeRoute.routeObjective() != null && !activeRoute.routeObjective().isBlank()) {
            return "SHORTEST".equalsIgnoreCase(activeRoute.routeObjective()) ? "SHORTEST" : "FASTEST";
        }

        return "FASTEST";
    }

    private static GeoPoint extractStationGeoPoint(Object rawLocation) {
        if (!(rawLocation instanceof Map<?, ?> map)) {
            return null;
        }
        Object latObj = map.get("latitude");
        Object lonObj = map.get("longitude");
        if (latObj instanceof Number latNum && lonObj instanceof Number lonNum) {
            return new GeoPoint(latNum.doubleValue(), lonNum.doubleValue());
        }

        return null;
    }

    private static double haversineMeters(GeoPoint a, GeoPoint b) {
        double lat1 = Math.toRadians(a.latitude());
        double lat2 = Math.toRadians(b.latitude());
        double dLat = Math.toRadians(b.latitude() - a.latitude());
        double dLon = Math.toRadians(b.longitude() - a.longitude());

        double sinLat = Math.sin(dLat / 2.0);
        double sinLon = Math.sin(dLon / 2.0);
        double h = sinLat * sinLat + Math.cos(lat1) * Math.cos(lat2) * sinLon * sinLon;

        return 2.0 * EARTH_RADIUS_METERS * Math.asin(Math.min(1.0, Math.sqrt(h)));
    }

    private static List<String> amenityKeywords(String category) {
        return switch (category) {
            case "CAFE" -> List.of("cafe", "café", "coffee", "cà phê", "highlands", "starbucks", "phúc long", "katinat");
            case "MALL" -> List.of("vincom", "aeon", "lotte", "royal city", "times city", "big c", "go!", "trung tâm thương mại", "mall", "plaza", "center");
            case "RESTAURANT" -> List.of("nhà hàng", "quán ăn", "ẩm thực", "food", "restaurant", "plaza");
            case "SUPERMARKET" -> List.of("winmart", "vinmart", "siêu thị", "big c", "go!", "coopmart", "mega market");
            case "HOSPITAL" -> List.of("bệnh viện", "vinmec", "phòng khám", "y tế");
            case "PARK" -> List.of("công viên", "hồ ", "park");
            case "PARKING" -> List.of("bãi đỗ", "bãi xe", "hầm", "parking");
            case "UNIVERSITY" -> List.of("đại học", "học viện", "trường");
            default -> List.of();
        };
    }

    private static String amenityLabelVi(String category) {
        return switch (category) {
            case "CAFE" -> "quán cafe";
            case "MALL" -> "trung tâm thương mại";
            case "RESTAURANT" -> "khu ăn uống / nhà hàng";
            case "SUPERMARKET" -> "siêu thị";
            case "HOSPITAL" -> "bệnh viện";
            case "PARK" -> "công viên";
            case "PARKING" -> "bãi đỗ xe";
            case "UNIVERSITY" -> "trường đại học";
            default -> "tiện ích xung quanh";
        };
    }

    private record AmenityMatchedStation(Map<String, Object> station, double sortScore) {
    }

    private static Map<String, Object> toGeoMap(GeoPoint point) {
        return Map.of("latitude", point.latitude(), "longitude", point.longitude());
    }

    private static double roundOneDecimal(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private static double roundTwoDecimals(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private static String formatKm(double meters) {
        return roundOneDecimal(meters / 1000.0) + " km";
    }

    private static String formatMin(double seconds) {
        return Math.max(1, Math.round(seconds / 60.0)) + " phút";
    }
}


package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.model.AuthenticatedUser;
import com.evroute.assistant.domain.model.LlmToolCall;
import com.evroute.assistant.domain.model.LlmToolDefinition;
import com.evroute.assistant.domain.model.MapAction;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EvRouteToolRegistryAdapter implements AssistantToolPort {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ChargingServiceClient chargingClient;
    private final RoutingServiceClient routingClient;
    private final IamServiceClient iamClient;
    private final HanoiLandmarkDirectory landmarkDirectory;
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
                case ToolDefinitionCatalog.TOOL_GET_STATION_DETAIL -> executeGetStationDetail(args, context);
                case ToolDefinitionCatalog.TOOL_ROUTE_POINT_TO_POINT -> executePointToPoint(args, context);
                case ToolDefinitionCatalog.TOOL_FIND_BEST_STATION -> executeFindBestStation(args, context);
                case ToolDefinitionCatalog.TOOL_PLAN_EV_TRIP -> executePlanEvTrip(args, context);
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
            return ToolExecutionOutcome.failure(
                    ToolDefinitionCatalog.TOOL_RESOLVE_HANOI_LANDMARK,
                    "Không tìm thấy địa danh '" + placeName + "' trong danh mục Hà Nội",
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
        boolean chargingRequired = fullResponse.path("chargingRequired").asBoolean(false);
        double totalDistanceMeters = fullResponse.path("totalDistanceMeters").asDouble(0);
        double totalDriveSec = fullResponse.path("totalDrivingDurationSeconds").asDouble(0);
        double totalChargeSec = fullResponse.path("totalChargingDurationSeconds").asDouble(0);
        double finalSoc = fullResponse.path("finalArrivalSocPercent").asDouble(0);

        List<Map<String, Object>> compactStops = new ArrayList<>();
        JsonNode stops = fullResponse.path("chargingStops");
        if (stops.isArray()) {
            for (JsonNode stop : stops) {
                JsonNode st = stop.path("station");
                Map<String, Object> stopSummary = new LinkedHashMap<>();
                stopSummary.put("stopSequence", stop.path("stopSequence").asInt());
                stopSummary.put("stationId", st.path("stationId").asString(""));
                stopSummary.put("stationName", st.path("name").asString(""));
                stopSummary.put("address", st.path("address").asString(""));
                stopSummary.put("arrivalSocPercent", roundOneDecimal(stop.path("arrivalSocPercent").asDouble()));
                stopSummary.put("departureSocPercent", roundOneDecimal(stop.path("departureSocPercent").asDouble()));
                stopSummary.put("estimatedChargeMinutes",
                        Math.max(1, Math.round(stop.path("estimatedChargeDurationSeconds").asDouble() / 60.0)));
                stopSummary.put("effectiveChargePowerKw",
                        stop.hasNonNull("effectiveChargePowerKw") ? stop.get("effectiveChargePowerKw").asDouble() : null);
                compactStops.add(stopSummary);
            }
        }

        Map<String, Object> llmSummary = new LinkedHashMap<>();
        llmSummary.put("chargingRequired", chargingRequired);
        llmSummary.put("totalDistanceKm", roundOneDecimal(totalDistanceMeters / 1000.0));
        llmSummary.put("totalDrivingMinutes", Math.max(1, Math.round(totalDriveSec / 60.0)));
        llmSummary.put("totalChargingMinutes", Math.round(totalChargeSec / 60.0));
        llmSummary.put("finalArrivalSocPercent", roundOneDecimal(finalSoc));
        llmSummary.put("chargingStops", compactStops);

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
                ? compactStops.size() + " điểm dừng sạc"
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


package com.evroute.assistant.domain.service;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.model.ActiveRouteContext;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.RecentStationReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConversationContextMemoryExtractor {

    private static final int MAX_RECENT_STATIONS = 8;

    private ConversationContextMemoryExtractor() {
    }

    public static ClientMapContext enrich(ClientMapContext clientContext, List<ChatMessage> storedMessages) {
        ClientMapContext base = clientContext == null ? ClientMapContext.empty() : clientContext;
        if (storedMessages == null || storedMessages.isEmpty()) {
            return base;
        }

        ActiveRouteContext resolvedRoute = base.activeRoute();
        if (resolvedRoute == null || !resolvedRoute.hasEndpoints()) {
            ActiveRouteContext extractedRoute = extractLatestRoute(storedMessages);
            if (extractedRoute != null) {
                resolvedRoute = extractedRoute;
            }
        }

        List<RecentStationReference> resolvedStations = base.recentStations();
        if (resolvedStations.isEmpty()) {
            resolvedStations = extractLatestStations(storedMessages);
        }

        return new ClientMapContext(
                base.userLocation(),
                base.viewportCenter(),
                base.viewportBbox(),
                base.selectedStationId(),
                resolvedRoute,
                resolvedStations
        );
    }

    private static ActiveRouteContext extractLatestRoute(List<ChatMessage> storedMessages) {
        for (int i = storedMessages.size() - 1; i >= 0; i--) {
            ChatMessage msg = storedMessages.get(i);
            if (msg.role() != MessageRole.ASSISTANT || msg.mapActions().isEmpty()) {
                continue;
            }

            for (int j = msg.mapActions().size() - 1; j >= 0; j--) {
                MapAction action = msg.mapActions().get(j);
                if (action.type() == MapActionType.SHOW_EV_TRIP_PLAN
                        || action.type() == MapActionType.SHOW_POINT_TO_POINT_ROUTE) {
                    ActiveRouteContext extracted = parseRouteFromPayload(action.payload());
                    if (extracted != null && extracted.hasEndpoints()) {
                        return extracted;
                    }
                }
            }
        }

        return null;
    }

    private static List<RecentStationReference> extractLatestStations(List<ChatMessage> storedMessages) {
        for (int i = storedMessages.size() - 1; i >= 0; i--) {
            ChatMessage msg = storedMessages.get(i);
            if (msg.role() != MessageRole.ASSISTANT || msg.mapActions().isEmpty()) {
                continue;
            }

            Map<String, RecentStationReference> byId = new LinkedHashMap<>();
            for (MapAction action : msg.mapActions()) {
                collectStationsFromAction(action, byId);
            }

            if (!byId.isEmpty()) {
                List<RecentStationReference> indexed = new ArrayList<>(Math.min(MAX_RECENT_STATIONS, byId.size()));
                int idx = 1;
                for (RecentStationReference ref : byId.values()) {
                    if (indexed.size() >= MAX_RECENT_STATIONS) {
                        break;
                    }
                    indexed.add(new RecentStationReference(
                            idx++,
                            ref.stationId(),
                            ref.name(),
                            ref.address(),
                            ref.latitude(),
                            ref.longitude()
                    ));
                }

                return List.copyOf(indexed);
            }
        }

        return List.of();
    }

    private static void collectStationsFromAction(MapAction action, Map<String, RecentStationReference> target) {
        Map<String, Object> payload = action.payload();
        if (payload == null || payload.isEmpty()) {
            return;
        }

        switch (action.type()) {
            case HIGHLIGHT_STATIONS -> {
                Object rawStations = payload.get("stations");
                if (rawStations instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof Map<?, ?> map) {
                            addStationRef(
                                    target,
                                    asString(map.get("stationId")),
                                    asString(map.get("name")),
                                    asString(map.get("address")),
                                    extractGeoPoint(map.get("location"))
                            );
                        }
                    }
                }
            }
            case SHOW_BEST_STATIONS -> {
                Object rawResult = payload.get("bestStationResult");
                if (rawResult instanceof Map<?, ?> resultMap
                        && resultMap.get("recommendations") instanceof List<?> recs) {
                    for (Object rec : recs) {
                        if (rec instanceof Map<?, ?> recMap && recMap.get("station") instanceof Map<?, ?> stMap) {
                            addStationRef(
                                    target,
                                    asString(stMap.get("stationId")),
                                    asString(stMap.get("name")),
                                    asString(stMap.get("address")),
                                    extractGeoPoint(stMap.get("location"))
                            );
                        }
                    }
                }
            }
            case SHOW_EV_TRIP_PLAN -> {
                Object rawResult = payload.get("tripPlanResult");
                if (rawResult instanceof Map<?, ?> resultMap
                        && resultMap.get("chargingStops") instanceof List<?> stops) {
                    for (Object stop : stops) {
                        if (stop instanceof Map<?, ?> stopMap && stopMap.get("station") instanceof Map<?, ?> stMap) {
                            addStationRef(
                                    target,
                                    asString(stMap.get("stationId")),
                                    asString(stMap.get("name")),
                                    asString(stMap.get("address")),
                                    extractGeoPoint(stMap.get("location"))
                            );
                        }
                    }
                }
            }
            case FOCUS_STATION -> addStationRef(
                    target,
                    asString(payload.get("stationId")),
                    asString(payload.get("stationName")),
                    null,
                    extractGeoPoint(payload.get("location"))
            );
            default -> {
                // Other action types do not carry station lists.
            }
        }
    }

    private static void addStationRef(
            Map<String, RecentStationReference> target,
            String stationId,
            String name,
            String address,
            GeoPoint location
    ) {
        if (stationId == null || stationId.isBlank() || name == null || name.isBlank()) {
            return;
        }
        target.putIfAbsent(stationId, new RecentStationReference(
                target.size() + 1,
                stationId,
                name,
                address,
                location != null ? location.latitude() : null,
                location != null ? location.longitude() : null
        ));
    }

    private static ActiveRouteContext parseRouteFromPayload(Map<String, Object> payload) {
        if (payload == null) {
            return null;
        }

        GeoPoint origin = extractGeoPoint(payload.get("origin"));
        GeoPoint destination = extractGeoPoint(payload.get("destination"));
        if (origin == null || destination == null) {
            return null;
        }

        Map<?, ?> energy = payload.get("vehicleEnergy") instanceof Map<?, ?> energyMap ? energyMap : Map.of();

        return new ActiveRouteContext(
                origin,
                asString(payload.get("originLabel")),
                destination,
                asString(payload.get("destinationLabel")),
                asString(payload.get("vehicleProfile")),
                asString(payload.get("routeObjective")) != null
                        ? asString(payload.get("routeObjective"))
                        : asString(payload.get("objective")),
                asDouble(energy.get("batteryCapacityKwh")),
                asDouble(energy.get("currentSocPercent")),
                asDouble(energy.get("minArrivalSocPercent")),
                asDouble(energy.get("targetChargeSocPercent")),
                asDouble(energy.get("consumptionKwhPer100Km")),
                asDouble(energy.get("maxVehicleChargePowerKw"))
        );
    }

    private static GeoPoint extractGeoPoint(Object raw) {
        if (!(raw instanceof Map<?, ?> map)) {
            return null;
        }
        Double lat = asDouble(map.get("latitude"));
        Double lon = asDouble(map.get("longitude"));
        if (lat == null || lon == null) {
            return null;
        }

        return new GeoPoint(lat, lon);
    }

    private static String asString(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.toString().trim();

        return text.isEmpty() ? null : text;
    }

    private static Double asDouble(Object raw) {
        if (raw instanceof Number num) {
            double val = num.doubleValue();
            return Double.isFinite(val) ? val : null;
        }
        if (raw == null) {
            return null;
        }
        try {
            double val = Double.parseDouble(raw.toString().trim());
            return Double.isFinite(val) ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

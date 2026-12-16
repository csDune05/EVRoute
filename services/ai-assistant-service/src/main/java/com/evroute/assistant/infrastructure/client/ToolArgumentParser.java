package com.evroute.assistant.infrastructure.client;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.model.ClientMapContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class ToolArgumentParser {

    private static final Set<String> VALID_SERVICE_TYPES = Set.of("CAR_CHARGING", "MOTORCYCLE_CHARGING", "BATTERY_SWAP");
    private static final Set<String> VALID_CURRENT_TYPES = Set.of("AC", "DC");
    private static final Set<String> VALID_VEHICLE_PROFILES = Set.of("CAR", "MOTORCYCLE");
    private static final Set<String> VALID_OBJECTIVES = Set.of("FASTEST", "SHORTEST");
    private static final Set<String> VALID_PRIORITY_PRESETS = Set.of(
            "BALANCED", "NEAREST", "FASTEST_ARRIVAL", "CHEAPEST", "HIGHEST_POWER", "MOST_AVAILABLE"
    );

    private ToolArgumentParser() {
    }

    static String stringArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val == null) {
            return null;
        }
        String text = val.toString().trim();
        return text.isEmpty() ? null : text;
    }

    static Double doubleArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Number num) {
            double parsed = num.doubleValue();
            return Double.isFinite(parsed) ? parsed : null;
        }
        try {
            double parsed = Double.parseDouble(val.toString().trim());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static Integer intArg(Map<String, Object> args, String key) {
        Double parsed = doubleArg(args, key);
        return parsed == null ? null : (int) Math.round(parsed);
    }

    static Boolean booleanArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Boolean bool) {
            return bool;
        }
        String text = val.toString().trim().toLowerCase(Locale.ROOT);
        if ("true".equals(text)) {
            return Boolean.TRUE;
        }
        if ("false".equals(text)) {
            return Boolean.FALSE;
        }
        return null;
    }

    static List<String> stringListArg(Map<String, Object> args, String key, Set<String> allowedUpper) {
        Object val = args.get(key);
        if (val == null) {
            return List.of();
        }
        List<String> rawItems = new ArrayList<>();
        if (val instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item != null) {
                    rawItems.add(item.toString());
                }
            }
        } else {
            for (String token : val.toString().split(",")) {
                rawItems.add(token);
            }
        }

        List<String> normalized = new ArrayList<>();
        for (String item : rawItems) {
            String upper = item.trim().toUpperCase(Locale.ROOT);
            if (!upper.isEmpty() && (allowedUpper == null || allowedUpper.contains(upper))) {
                normalized.add(upper);
            }
        }
        return List.copyOf(normalized);
    }

    static List<String> serviceTypesArg(Map<String, Object> args, String key) {
        return stringListArg(args, key, VALID_SERVICE_TYPES);
    }

    static List<String> currentTypesArg(Map<String, Object> args, String key) {
        return stringListArg(args, key, VALID_CURRENT_TYPES);
    }

    static String vehicleProfileArg(Map<String, Object> args, String key) {
        String raw = stringArg(args, key);
        if (raw == null) {
            return "CAR";
        }
        String upper = raw.toUpperCase(Locale.ROOT);
        return VALID_VEHICLE_PROFILES.contains(upper) ? upper : "CAR";
    }

    static String objectiveArg(Map<String, Object> args, String key) {
        String raw = stringArg(args, key);
        if (raw == null) {
            return "FASTEST";
        }
        String upper = raw.toUpperCase(Locale.ROOT);
        return VALID_OBJECTIVES.contains(upper) ? upper : "FASTEST";
    }

    static String priorityPresetArg(Map<String, Object> args, String key) {
        String raw = stringArg(args, key);
        if (raw == null) {
            return "BALANCED";
        }
        String upper = raw.toUpperCase(Locale.ROOT);
        return VALID_PRIORITY_PRESETS.contains(upper) ? upper : "BALANCED";
    }

    static Optional<UUID> uuidArg(Map<String, Object> args, String key) {
        String raw = stringArg(args, key);
        if (raw == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    static Optional<GeoPoint> resolvePoint(
            Map<String, Object> args,
            String latKey,
            String lonKey,
            ClientMapContext clientContext,
            boolean allowContextFallback
    ) {
        Double lat = doubleArg(args, latKey);
        Double lon = doubleArg(args, lonKey);
        if (lat != null && lon != null && isValidCoordinate(lat, lon)) {
            return Optional.of(new GeoPoint(lat, lon));
        }

        if (allowContextFallback && clientContext != null) {
            if (clientContext.userLocation() != null) {
                return Optional.of(clientContext.userLocation());
            }
            if (clientContext.viewportCenter() != null) {
                return Optional.of(clientContext.viewportCenter());
            }
        }

        return Optional.empty();
    }

    private static boolean isValidCoordinate(double lat, double lon) {
        return lat >= -90.0 && lat <= 90.0 && lon >= -180.0 && lon <= 180.0;
    }
}


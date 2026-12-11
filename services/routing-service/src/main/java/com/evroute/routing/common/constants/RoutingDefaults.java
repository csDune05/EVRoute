package com.evroute.routing.common.constants;

public final class RoutingDefaults {

    public static final double DEFAULT_SNAP_MAX_DISTANCE_METERS = 2000.0;
    public static final double DEFAULT_BBOX_INITIAL_BUFFER_DEGREES = 0.015;
    public static final double DEFAULT_BBOX_FALLBACK_BUFFER_DEGREES = 0.04;
    public static final int DEFAULT_MAX_CANDIDATES = 60;
    public static final int DEFAULT_TOP_RESULTS = 5;
    public static final int MAX_TOP_RESULTS = 20;
    public static final int DEFAULT_CORRIDOR_BUFFER_METERS = 3000;
    public static final int DEFAULT_MAX_CHARGING_STOPS = 3;
    public static final int MAX_CHARGING_STOPS = 5;

    private RoutingDefaults() {
    }
}

package com.evroute.charging.common.constants;

public final class ChargingQueryLimits {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MIN_PAGE_SIZE = 1;
    public static final int MAX_PAGE_SIZE = 100;
    public static final int DEFAULT_MAP_PINS_LIMIT = 2000;
    public static final int MIN_MAP_PINS_LIMIT = 1;
    public static final int MAX_MAP_PINS_LIMIT = 2000;
    public static final int DEFAULT_NEARBY_RADIUS_METERS = 5000;
    public static final int MIN_NEARBY_RADIUS_METERS = 100;
    public static final int MAX_NEARBY_RADIUS_METERS = 100000;
    public static final int DEFAULT_CELL_SIZE_METERS = 1000;
    public static final int MIN_CELL_SIZE_METERS = 250;
    public static final int MAX_CELL_SIZE_METERS = 10000;
    public static final int MIN_SEARCH_QUERY_LENGTH = 2;
    public static final int MAX_SEARCH_QUERY_LENGTH = 200;
    public static final int MIN_OPERATOR_QUERY_LENGTH = 1;
    public static final int MAX_OPERATOR_QUERY_LENGTH = 100;
    public static final int MAX_CITY_NAME_LENGTH = 100;
    public static final int MAX_FILTER_AREA_IDS = 50;
    public static final int MAX_FILTER_OPERATOR_IDS = 50;
    public static final int MAX_FILTER_CONNECTOR_CODES = 30;
    public static final int MAX_CONNECTOR_CODE_LENGTH = 50;
    public static final int DEFAULT_SNAPSHOT_BATCH_SIZE = 200;
    public static final int MIN_SNAPSHOT_BATCH_SIZE = 50;
    public static final int MAX_SNAPSHOT_BATCH_SIZE = 500;
    public static final String DEFAULT_CURRENCY = "VND";

    private ChargingQueryLimits() {
    }
}

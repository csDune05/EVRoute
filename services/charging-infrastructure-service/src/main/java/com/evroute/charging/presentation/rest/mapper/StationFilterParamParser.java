package com.evroute.charging.presentation.rest.mapper;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.constants.GeoConstants;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.error.FieldViolation;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class StationFilterParamParser {

    public SearchStationsQuery parseSearchStationsQuery(
            RawStationFilterParams raw,
            String sortRaw,
            String pageRaw,
            String sizeRaw
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        StationFilterCriteria criteria = parseCriteria(raw, false, violations);
        StationSort sort = parseSort(sortRaw, violations);
        int page = parseIntOrDefault(pageRaw, ChargingQueryLimits.DEFAULT_PAGE, "page", violations);
        int size = parseIntOrDefault(sizeRaw, ChargingQueryLimits.DEFAULT_PAGE_SIZE, "size", violations);
        validatePagination(page, size, violations);

        throwIfInvalid(violations);

        return new SearchStationsQuery(criteria, sort, page, size);
    }

    public GetStationMapPinsQuery parseMapPinsQuery(
            RawStationFilterParams raw,
            String limitRaw
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        StationFilterCriteria criteria = parseCriteria(raw, false, violations);
        int limit = parseIntOrDefault(limitRaw, ChargingQueryLimits.DEFAULT_MAP_PINS_LIMIT, "limit", violations);

        if (limit < ChargingQueryLimits.MIN_MAP_PINS_LIMIT || limit > ChargingQueryLimits.MAX_MAP_PINS_LIMIT) {
            violations.add(new FieldViolation(
                    "limit",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_MAP_PINS_LIMIT
                            + ", " + ChargingQueryLimits.MAX_MAP_PINS_LIMIT + "]"
            ));
        }

        throwIfInvalid(violations);

        return new GetStationMapPinsQuery(criteria, limit);
    }

    public FindNearbyStationsQuery parseNearbyStationsQuery(
            String latitudeRaw,
            String longitudeRaw,
            String radiusMetersRaw,
            RawStationFilterParams raw,
            String pageRaw,
            String sizeRaw
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        Double latitude = parseRequiredDouble(latitudeRaw, "latitude", violations);
        Double longitude = parseRequiredDouble(longitudeRaw, "longitude", violations);
        GeoPoint origin = buildGeoPoint(latitude, longitude, violations);

        int radiusMeters = parseIntOrDefault(
                radiusMetersRaw,
                ChargingQueryLimits.DEFAULT_NEARBY_RADIUS_METERS,
                "radiusMeters",
                violations
        );
        if (radiusMeters < ChargingQueryLimits.MIN_NEARBY_RADIUS_METERS
                || radiusMeters > ChargingQueryLimits.MAX_NEARBY_RADIUS_METERS) {
            violations.add(new FieldViolation(
                    "radiusMeters",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_NEARBY_RADIUS_METERS
                            + ", " + ChargingQueryLimits.MAX_NEARBY_RADIUS_METERS + "]"
            ));
        }

        StationFilterCriteria criteria = parseCriteria(raw, false, violations);
        int page = parseIntOrDefault(pageRaw, ChargingQueryLimits.DEFAULT_PAGE, "page", violations);
        int size = parseIntOrDefault(sizeRaw, ChargingQueryLimits.DEFAULT_PAGE_SIZE, "size", violations);
        validatePagination(page, size, violations);

        throwIfInvalid(violations);

        return new FindNearbyStationsQuery(origin, radiusMeters, criteria, page, size);
    }

    public GetStationStatisticsQuery parseStatisticsQuery(
            String groupByRaw,
            RawStationFilterParams raw
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        StationStatisticDimension groupBy = parseRequiredEnum(
                groupByRaw, StationStatisticDimension.class, "groupBy", violations
        );
        StationFilterCriteria criteria = parseCriteria(raw, false, violations);

        throwIfInvalid(violations);

        return new GetStationStatisticsQuery(groupBy, criteria);
    }

    public GetStationDensityQuery parseDensityQuery(
            String cellSizeMetersRaw,
            RawStationFilterParams raw
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        int cellSizeMeters = parseIntOrDefault(
                cellSizeMetersRaw,
                ChargingQueryLimits.DEFAULT_CELL_SIZE_METERS,
                "cellSizeMeters",
                violations
        );
        if (cellSizeMeters < ChargingQueryLimits.MIN_CELL_SIZE_METERS
                || cellSizeMeters > ChargingQueryLimits.MAX_CELL_SIZE_METERS) {
            violations.add(new FieldViolation(
                    "cellSizeMeters",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_CELL_SIZE_METERS
                            + ", " + ChargingQueryLimits.MAX_CELL_SIZE_METERS + "]"
            ));
        }
        StationFilterCriteria criteria = parseCriteria(raw, true, violations);

        throwIfInvalid(violations);

        return new GetStationDensityQuery(criteria.boundingBox(), cellSizeMeters, criteria);
    }

    public StationFilterCriteria parseFilterCriteria(
            RawStationFilterParams raw,
            boolean bboxRequired
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        StationFilterCriteria criteria = parseCriteria(raw, bboxRequired, violations);

        throwIfInvalid(violations);

        return criteria;
    }

    private StationFilterCriteria parseCriteria(
            RawStationFilterParams raw,
            boolean bboxRequired,
            List<FieldViolation> violations
    ) {
        String searchQuery = parseSearchQuery(raw.q(), violations);
        BoundingBox boundingBox = parseBoundingBox(raw.bbox(), bboxRequired, violations);
        List<Integer> areaIds = parseAreaIds(raw.administrativeAreaIds(), violations);
        List<UUID> operatorIds = parseOperatorIds(raw.operatorIds(), violations);
        Set<StationServiceType> serviceTypes = parseEnumSet(
                raw.serviceTypes(), StationServiceType.class, "serviceTypes", violations
        );
        List<String> connectorCodes = parseConnectorCodes(raw.connectorTypeCodes(), violations);
        Set<ChargingCurrentType> currentTypes = parseEnumSet(
                raw.currentTypes(), ChargingCurrentType.class, "currentTypes", violations
        );
        BigDecimal minPowerKw = parseOptionalBigDecimal(raw.minPowerKw(), "minPowerKw", violations);
        BigDecimal maxPowerKw = parseOptionalBigDecimal(raw.maxPowerKw(), "maxPowerKw", violations);
        validatePowerBounds(minPowerKw, maxPowerKw, violations);

        ServicePriceType priceType = parseOptionalEnum(
                raw.priceType(), ServicePriceType.class, "priceType", violations
        );
        BigDecimal maxPriceAmount = parseOptionalBigDecimal(raw.maxPriceAmount(), "maxPriceAmount", violations);
        validatePriceBounds(priceType, maxPriceAmount, violations);

        Boolean hasPrice = parseOptionalBoolean(raw.hasPrice(), "hasPrice", violations);
        Boolean openNow = parseOptionalBoolean(raw.openNow(), "openNow", violations);
        Boolean includeUnknown = parseOptionalBoolean(
                raw.includeUnknownOpeningHours(), "includeUnknownOpeningHours", violations
        );
        Boolean bookable = parseOptionalBoolean(raw.bookable(), "bookable", violations);
        Set<StationStatus> statuses = parseEnumSet(
                raw.statuses(), StationStatus.class, "statuses", violations
        );

        if (!violations.isEmpty()) {
            return null;
        }

        return StationFilterCriteria.builder()
                .searchQuery(searchQuery)
                .boundingBox(boundingBox)
                .administrativeAreaIds(areaIds)
                .operatorIds(operatorIds)
                .serviceTypes(serviceTypes)
                .connectorTypeCodes(connectorCodes)
                .currentTypes(currentTypes)
                .minPowerKw(minPowerKw)
                .maxPowerKw(maxPowerKw)
                .servicePriceType(priceType)
                .maxPriceAmount(maxPriceAmount)
                .hasPrice(hasPrice)
                .openNow(openNow)
                .includeUnknownOpeningHours(Boolean.TRUE.equals(includeUnknown))
                .bookable(bookable)
                .statuses(statuses)
                .build();
    }

    private static String parseSearchQuery(String raw, List<FieldViolation> violations) {
        if (raw == null) {
            return null;
        }

        String trimmed = raw.trim();
        if (trimmed.length() < ChargingQueryLimits.MIN_SEARCH_QUERY_LENGTH
                || trimmed.length() > ChargingQueryLimits.MAX_SEARCH_QUERY_LENGTH) {
            violations.add(new FieldViolation(
                    "q",
                    "độ dài phải nằm trong khoảng [" + ChargingQueryLimits.MIN_SEARCH_QUERY_LENGTH
                            + ", " + ChargingQueryLimits.MAX_SEARCH_QUERY_LENGTH + "] ký tự"
            ));
            return null;
        }

        return trimmed;
    }

    private static BoundingBox parseBoundingBox(
            String raw,
            boolean required,
            List<FieldViolation> violations
    ) {
        if (raw == null) {
            if (required) {
                violations.add(new FieldViolation("bbox", "tham số bbox là bắt buộc"));
            }
            return null;
        }

        try {
            return BoundingBox.parse(raw);
        } catch (DomainException ex) {
            violations.addAll(ex.violations());
            return null;
        }
    }

    private static List<Integer> parseAreaIds(List<String> rawValues, List<FieldViolation> violations) {
        List<String> tokens = splitCommaTokens(rawValues);
        if (tokens.isEmpty()) {
            return List.of();
        }
        if (tokens.size() > ChargingQueryLimits.MAX_FILTER_AREA_IDS) {
            violations.add(new FieldViolation(
                    "administrativeAreaIds",
                    "tối đa " + ChargingQueryLimits.MAX_FILTER_AREA_IDS + " giá trị"
            ));
            return List.of();
        }

        List<Integer> ids = new ArrayList<>(tokens.size());
        for (String token : tokens) {
            try {
                int id = Integer.parseInt(token);
                if (id < 1) {
                    violations.add(new FieldViolation("administrativeAreaIds", "mỗi ID phải >= 1"));
                    return List.of();
                }
                ids.add(id);
            } catch (NumberFormatException ex) {
                violations.add(new FieldViolation(
                        "administrativeAreaIds",
                        "giá trị không phải số nguyên hợp lệ: " + token
                ));
                return List.of();
            }
        }

        return List.copyOf(ids);
    }

    private static List<UUID> parseOperatorIds(List<String> rawValues, List<FieldViolation> violations) {
        List<String> tokens = splitCommaTokens(rawValues);
        if (tokens.isEmpty()) {
            return List.of();
        }
        if (tokens.size() > ChargingQueryLimits.MAX_FILTER_OPERATOR_IDS) {
            violations.add(new FieldViolation(
                    "operatorIds",
                    "tối đa " + ChargingQueryLimits.MAX_FILTER_OPERATOR_IDS + " giá trị"
            ));
            return List.of();
        }

        List<UUID> ids = new ArrayList<>(tokens.size());
        for (String token : tokens) {
            try {
                ids.add(UUID.fromString(token));
            } catch (IllegalArgumentException ex) {
                violations.add(new FieldViolation("operatorIds", "giá trị không phải UUID hợp lệ: " + token));
                return List.of();
            }
        }

        return List.copyOf(ids);
    }

    private static List<String> parseConnectorCodes(List<String> rawValues, List<FieldViolation> violations) {
        List<String> tokens = splitCommaTokens(rawValues);
        if (tokens.isEmpty()) {
            return List.of();
        }
        if (tokens.size() > ChargingQueryLimits.MAX_FILTER_CONNECTOR_CODES) {
            violations.add(new FieldViolation(
                    "connectorTypeCodes",
                    "tối đa " + ChargingQueryLimits.MAX_FILTER_CONNECTOR_CODES + " giá trị"
            ));
            return List.of();
        }

        Set<String> unique = new LinkedHashSet<>();
        for (String token : tokens) {
            if (token.isBlank() || token.length() > ChargingQueryLimits.MAX_CONNECTOR_CODE_LENGTH) {
                violations.add(new FieldViolation(
                        "connectorTypeCodes",
                        "mỗi mã đầu nối phải không rỗng và tối đa "
                                + ChargingQueryLimits.MAX_CONNECTOR_CODE_LENGTH + " ký tự"
                ));
                return List.of();
            }
            unique.add(token);
        }

        return List.copyOf(unique);
    }

    private static <E extends Enum<E>> Set<E> parseEnumSet(
            List<String> rawValues,
            Class<E> enumClass,
            String field,
            List<FieldViolation> violations
    ) {
        List<String> tokens = splitCommaTokens(rawValues);
        if (tokens.isEmpty()) {
            return Set.of();
        }

        Set<E> result = new LinkedHashSet<>();
        for (String token : tokens) {
            try {
                result.add(Enum.valueOf(enumClass, token));
            } catch (IllegalArgumentException ex) {
                violations.add(new FieldViolation(field, "giá trị không hợp lệ: " + token));
                return Set.of();
            }
        }

        return Set.copyOf(result);
    }

    private static <E extends Enum<E>> E parseRequiredEnum(
            String raw,
            Class<E> enumClass,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            violations.add(new FieldViolation(field, "tham số bắt buộc không được để trống"));
            return null;
        }

        try {
            return Enum.valueOf(enumClass, raw.trim());
        } catch (IllegalArgumentException ex) {
            violations.add(new FieldViolation(field, "giá trị không hợp lệ: " + raw.trim()));
            return null;
        }
    }

    private static <E extends Enum<E>> E parseOptionalEnum(
            String raw,
            Class<E> enumClass,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return Enum.valueOf(enumClass, raw.trim());
        } catch (IllegalArgumentException ex) {
            violations.add(new FieldViolation(field, "giá trị không hợp lệ: " + raw.trim()));
            return null;
        }
    }

    private static BigDecimal parseOptionalBigDecimal(
            String raw,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            violations.add(new FieldViolation(field, "không phải số hợp lệ"));
            return null;
        }
    }

    private static Boolean parseOptionalBoolean(
            String raw,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String trimmed = raw.trim();
        if ("true".equalsIgnoreCase(trimmed)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(trimmed)) {
            return Boolean.FALSE;
        }

        violations.add(new FieldViolation(field, "phải là giá trị boolean (true hoặc false)"));
        return null;
    }

    private static Double parseRequiredDouble(
            String raw,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            violations.add(new FieldViolation(field, "tham số bắt buộc không được để trống"));
            return null;
        }

        try {
            double value = Double.parseDouble(raw.trim());
            if (!Double.isFinite(value)) {
                violations.add(new FieldViolation(field, "không phải số hợp lệ"));
                return null;
            }
            return value;
        } catch (NumberFormatException ex) {
            violations.add(new FieldViolation(field, "không phải số hợp lệ"));
            return null;
        }
    }

    private static GeoPoint buildGeoPoint(
            Double latitude,
            Double longitude,
            List<FieldViolation> violations
    ) {
        if (latitude == null || longitude == null) {
            return null;
        }

        boolean valid = true;
        if (latitude < GeoConstants.MIN_LATITUDE || latitude > GeoConstants.MAX_LATITUDE) {
            violations.add(new FieldViolation("latitude", "phải nằm trong khoảng [-90, 90]"));
            valid = false;
        }
        if (longitude < GeoConstants.MIN_LONGITUDE || longitude > GeoConstants.MAX_LONGITUDE) {
            violations.add(new FieldViolation("longitude", "phải nằm trong khoảng [-180, 180]"));
            valid = false;
        }

        return valid ? new GeoPoint(latitude, longitude) : null;
    }

    private static int parseIntOrDefault(
            String raw,
            int defaultValue,
            String field,
            List<FieldViolation> violations
    ) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }

        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            violations.add(new FieldViolation(field, "không phải số nguyên hợp lệ"));
            return defaultValue;
        }
    }

    private static StationSort parseSort(String sortRaw, List<FieldViolation> violations) {
        try {
            return StationSort.parse(sortRaw);
        } catch (DomainException ex) {
            violations.addAll(ex.violations());
            return StationSort.DEFAULT;
        }
    }

    private static void validatePowerBounds(
            BigDecimal minPowerKw,
            BigDecimal maxPowerKw,
            List<FieldViolation> violations
    ) {
        if (minPowerKw != null && minPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            violations.add(new FieldViolation("minPowerKw", "phải lớn hơn 0"));
        }
        if (maxPowerKw != null && maxPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            violations.add(new FieldViolation("maxPowerKw", "phải lớn hơn 0"));
        }
        if (minPowerKw != null && maxPowerKw != null && minPowerKw.compareTo(maxPowerKw) > 0) {
            violations.add(new FieldViolation("minPowerKw", "phải nhỏ hơn hoặc bằng maxPowerKw"));
        }
    }

    private static void validatePriceBounds(
            ServicePriceType priceType,
            BigDecimal maxPriceAmount,
            List<FieldViolation> violations
    ) {
        if (maxPriceAmount != null) {
            if (maxPriceAmount.compareTo(BigDecimal.ZERO) < 0) {
                violations.add(new FieldViolation("maxPriceAmount", "phải lớn hơn hoặc bằng 0"));
            }
            if (priceType == null) {
                violations.add(new FieldViolation(
                        "priceType",
                        "bắt buộc gửi kèm priceType khi lọc theo maxPriceAmount"
                ));
            }
        }
    }

    private static List<String> splitCommaTokens(List<String> rawValues) {
        if (rawValues == null || rawValues.isEmpty()) {
            return List.of();
        }

        List<String> tokens = new ArrayList<>();
        for (String item : rawValues) {
            if (item == null || item.isBlank()) {
                continue;
            }
            for (String part : item.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    tokens.add(trimmed);
                }
            }
        }

        return tokens;
    }

    private static void validatePagination(int page, int size, List<FieldViolation> violations) {
        if (page < 0) {
            violations.add(new FieldViolation("page", "phải lớn hơn hoặc bằng 0"));
        }
        if (size < ChargingQueryLimits.MIN_PAGE_SIZE || size > ChargingQueryLimits.MAX_PAGE_SIZE) {
            violations.add(new FieldViolation(
                    "size",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_PAGE_SIZE
                            + ", " + ChargingQueryLimits.MAX_PAGE_SIZE + "]"
            ));
        }
    }

    private static void throwIfInvalid(List<FieldViolation> violations) {
        if (!violations.isEmpty()) {
            throw DomainException.invalidFields(violations);
        }
    }

    public record RawStationFilterParams(
            String q,
            String bbox,
            List<String> administrativeAreaIds,
            List<String> operatorIds,
            List<String> serviceTypes,
            List<String> connectorTypeCodes,
            List<String> currentTypes,
            String minPowerKw,
            String maxPowerKw,
            String priceType,
            String maxPriceAmount,
            String hasPrice,
            String openNow,
            String includeUnknownOpeningHours,
            String bookable,
            List<String> statuses
    ) {
    }
}

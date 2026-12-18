package com.evroute.charging.domain.model.valueobject;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.constants.VietnameseTextNormalizer;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record StationFilterCriteria(
        String searchQuery,
        String normalizedSearchQuery,
        BoundingBox boundingBox,
        List<Integer> administrativeAreaIds,
        List<UUID> operatorIds,
        Set<StationServiceType> serviceTypes,
        List<String> connectorTypeCodes,
        Set<ChargingCurrentType> currentTypes,
        BigDecimal minPowerKw,
        BigDecimal maxPowerKw,
        ServicePriceType servicePriceType,
        BigDecimal maxPriceAmount,
        Boolean hasPrice,
        Boolean openNow,
        boolean includeUnknownOpeningHours,
        Boolean bookable,
        Set<StationStatus> statuses
) {

    public StationFilterCriteria {
        if (searchQuery != null) {
            String trimmed = searchQuery.trim();
            if (trimmed.length() < ChargingQueryLimits.MIN_SEARCH_QUERY_LENGTH
                    || trimmed.length() > ChargingQueryLimits.MAX_SEARCH_QUERY_LENGTH) {
                throw DomainException.invalidField(
                        "q",
                        "độ dài phải nằm trong khoảng [2, 200] ký tự"
                );
            }
            searchQuery = trimmed;
            normalizedSearchQuery = VietnameseTextNormalizer.normalize(trimmed);
        } else {
            normalizedSearchQuery = null;
        }

        administrativeAreaIds = administrativeAreaIds == null ? List.of() : List.copyOf(administrativeAreaIds);
        validateAreaIds(administrativeAreaIds);

        operatorIds = operatorIds == null ? List.of() : List.copyOf(operatorIds);
        if (operatorIds.size() > ChargingQueryLimits.MAX_FILTER_OPERATOR_IDS) {
            throw DomainException.invalidField("operatorIds", "tối đa 50 giá trị");
        }

        serviceTypes = serviceTypes == null ? Set.of() : Set.copyOf(serviceTypes);

        connectorTypeCodes = connectorTypeCodes == null ? List.of() : List.copyOf(connectorTypeCodes);
        validateConnectorCodes(connectorTypeCodes);

        currentTypes = currentTypes == null ? Set.of() : Set.copyOf(currentTypes);

        validatePowerBounds(minPowerKw, maxPowerKw);
        validatePriceFilter(servicePriceType, maxPriceAmount);

        statuses = (statuses == null || statuses.isEmpty())
                ? Set.of(StationStatus.ACTIVE)
                : Set.copyOf(statuses);
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean hasServiceOrCapabilityOrPriceFilter() {
        return !operatorIds.isEmpty()
                || !serviceTypes.isEmpty()
                || hasChargingCapabilityFilter()
                || servicePriceType != null
                || maxPriceAmount != null
                || hasPrice != null;
    }

    public boolean hasChargingCapabilityFilter() {
        return !connectorTypeCodes.isEmpty()
                || !currentTypes.isEmpty()
                || minPowerKw != null
                || maxPowerKw != null;
    }

    private static void validateAreaIds(List<Integer> areaIds) {
        if (areaIds.size() > ChargingQueryLimits.MAX_FILTER_AREA_IDS) {
            throw DomainException.invalidField("administrativeAreaIds", "tối đa 50 giá trị");
        }

        for (Integer id : areaIds) {
            if (id == null || id < 1) {
                throw DomainException.invalidField("administrativeAreaIds", "mỗi ID phải >= 1");
            }
        }
    }

    private static void validateConnectorCodes(List<String> codes) {
        if (codes.size() > ChargingQueryLimits.MAX_FILTER_CONNECTOR_CODES) {
            throw DomainException.invalidField("connectorTypeCodes", "tối đa 30 giá trị");
        }

        for (String code : codes) {
            if (code == null || code.isBlank()
                    || code.length() > ChargingQueryLimits.MAX_CONNECTOR_CODE_LENGTH) {
                throw DomainException.invalidField(
                        "connectorTypeCodes",
                        "mỗi mã đầu nối phải không rỗng và tối đa 50 ký tự"
                );
            }
        }
    }

    private static void validatePowerBounds(BigDecimal minPowerKw, BigDecimal maxPowerKw) {
        if (minPowerKw != null && minPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("minPowerKw", "phải lớn hơn 0");
        }
        if (maxPowerKw != null && maxPowerKw.compareTo(BigDecimal.ZERO) <= 0) {
            throw DomainException.invalidField("maxPowerKw", "phải lớn hơn 0");
        }
        if (minPowerKw != null && maxPowerKw != null && minPowerKw.compareTo(maxPowerKw) > 0) {
            throw DomainException.invalidField("minPowerKw", "phải nhỏ hơn hoặc bằng maxPowerKw");
        }
    }

    private static void validatePriceFilter(ServicePriceType servicePriceType, BigDecimal maxPriceAmount) {
        if (maxPriceAmount != null) {
            if (maxPriceAmount.compareTo(BigDecimal.ZERO) < 0) {
                throw DomainException.invalidField("maxPriceAmount", "phải lớn hơn hoặc bằng 0");
            }
            if (servicePriceType == null) {
                throw DomainException.invalidField(
                        "priceType",
                        "bắt buộc gửi kèm priceType khi lọc theo maxPriceAmount"
                );
            }
        }
    }

    public static final class Builder {

        private String searchQuery;
        private BoundingBox boundingBox;
        private List<Integer> administrativeAreaIds;
        private List<UUID> operatorIds;
        private Set<StationServiceType> serviceTypes;
        private List<String> connectorTypeCodes;
        private Set<ChargingCurrentType> currentTypes;
        private BigDecimal minPowerKw;
        private BigDecimal maxPowerKw;
        private ServicePriceType servicePriceType;
        private BigDecimal maxPriceAmount;
        private Boolean hasPrice;
        private Boolean openNow;
        private boolean includeUnknownOpeningHours;
        private Boolean bookable;
        private Set<StationStatus> statuses;

        private Builder() {
        }

        public Builder searchQuery(String searchQuery) {
            this.searchQuery = searchQuery;
            return this;
        }

        public Builder boundingBox(BoundingBox boundingBox) {
            this.boundingBox = boundingBox;
            return this;
        }

        public Builder administrativeAreaIds(List<Integer> administrativeAreaIds) {
            this.administrativeAreaIds = administrativeAreaIds;
            return this;
        }

        public Builder operatorIds(List<UUID> operatorIds) {
            this.operatorIds = operatorIds;
            return this;
        }

        public Builder serviceTypes(Set<StationServiceType> serviceTypes) {
            this.serviceTypes = serviceTypes;
            return this;
        }

        public Builder connectorTypeCodes(List<String> connectorTypeCodes) {
            this.connectorTypeCodes = connectorTypeCodes;
            return this;
        }

        public Builder currentTypes(Set<ChargingCurrentType> currentTypes) {
            this.currentTypes = currentTypes;
            return this;
        }

        public Builder minPowerKw(BigDecimal minPowerKw) {
            this.minPowerKw = minPowerKw;
            return this;
        }

        public Builder maxPowerKw(BigDecimal maxPowerKw) {
            this.maxPowerKw = maxPowerKw;
            return this;
        }

        public Builder servicePriceType(ServicePriceType servicePriceType) {
            this.servicePriceType = servicePriceType;
            return this;
        }

        public Builder maxPriceAmount(BigDecimal maxPriceAmount) {
            this.maxPriceAmount = maxPriceAmount;
            return this;
        }

        public Builder hasPrice(Boolean hasPrice) {
            this.hasPrice = hasPrice;
            return this;
        }

        public Builder openNow(Boolean openNow) {
            this.openNow = openNow;
            return this;
        }

        public Builder includeUnknownOpeningHours(boolean includeUnknownOpeningHours) {
            this.includeUnknownOpeningHours = includeUnknownOpeningHours;
            return this;
        }

        public Builder bookable(Boolean bookable) {
            this.bookable = bookable;
            return this;
        }

        public Builder statuses(Set<StationStatus> statuses) {
            this.statuses = statuses;
            return this;
        }

        public StationFilterCriteria build() {
            return new StationFilterCriteria(
                    searchQuery,
                    null,
                    boundingBox,
                    administrativeAreaIds,
                    operatorIds,
                    serviceTypes,
                    connectorTypeCodes,
                    currentTypes,
                    minPowerKw,
                    maxPowerKw,
                    servicePriceType,
                    maxPriceAmount,
                    hasPrice,
                    openNow,
                    includeUnknownOpeningHours,
                    bookable,
                    statuses
            );
        }
    }
}

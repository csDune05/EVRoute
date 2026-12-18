package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.AdministrativeAreaSummary;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.OperatorSummary;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.BatterySwapAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.service.AvailabilityEvaluator;
import com.evroute.charging.domain.service.EffectivePriceResolver;
import com.evroute.charging.domain.service.OpeningHoursEvaluator;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.SwapCapabilityRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StationSummaryAssembler {

    private final OpeningHoursEvaluator openingHoursEvaluator;
    private final EffectivePriceResolver effectivePriceResolver;
    private final AvailabilityEvaluator availabilityEvaluator;

    public List<DailyOpeningHours> toDailyOpeningHours(List<OpeningPeriodRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }

        Map<DayOfWeekCode, List<OpeningPeriod>> grouped = new EnumMap<>(DayOfWeekCode.class);
        for (OpeningPeriodRow row : rows) {
            grouped.computeIfAbsent(row.dayOfWeek(), ignored -> new ArrayList<>())
                    .add(new OpeningPeriod(row.periodNumber(), row.periodType(), row.opensAt(), row.closesAt()));
        }

        List<DailyOpeningHours> result = new ArrayList<>(grouped.size());
        for (Map.Entry<DayOfWeekCode, List<OpeningPeriod>> entry : grouped.entrySet()) {
            entry.getValue().sort(Comparator.comparingInt(OpeningPeriod::periodNumber));
            result.add(new DailyOpeningHours(entry.getKey(), entry.getValue()));
        }

        return List.copyOf(result);
    }

    public StationSummary toStationSummary(
            StationCoreRow core,
            List<StationServiceRow> serviceRows,
            List<ChargingCapabilityRow> chargingRows,
            List<ServicePriceRow> priceRows,
            List<DailyOpeningHours> openingHours,
            Instant evaluationTime
    ) {
        List<StationServiceType> serviceTypes = extractDistinctServiceTypes(serviceRows);
        List<OperatorSummary> operators = extractDistinctOperators(serviceRows);
        List<ConnectorTypeSummary> connectors = extractDistinctConnectors(chargingRows);
        BigDecimal maxPowerKw = extractMaximumPowerKw(chargingRows);
        OpeningStatus openingStatus = openingHoursEvaluator.evaluate(openingHours, core.timezone(), evaluationTime);
        List<ServicePrice> domainPrices = priceRows.stream().map(StationSummaryAssembler::toServicePrice).toList();
        List<PriceSummary> referencePrices = effectivePriceResolver.summarizeEffectivePrices(
                domainPrices,
                core.timezone(),
                evaluationTime
        );

        return new StationSummary(
                core.id(),
                core.name(),
                core.addressText(),
                toGeoPoint(core),
                toAreaSummary(core),
                core.timezone(),
                core.status(),
                core.bookable(),
                serviceTypes,
                operators,
                connectors,
                maxPowerKw,
                openingStatus,
                referencePrices,
                core.phoneNumber(),
                core.imageUrl(),
                core.lastVerifiedAt(),
                core.updatedAt()
        );
    }

    public StationDetail toStationDetail(
            StationCoreRow core,
            List<StationServiceRow> serviceRows,
            List<ChargingCapabilityRow> chargingRows,
            List<SwapCapabilityRow> swapRows,
            List<ServicePriceRow> priceRows,
            List<OpeningPeriodRow> openingRows,
            Instant evaluationTime
    ) {
        List<DailyOpeningHours> openingHours = toDailyOpeningHours(openingRows);
        StationSummary summary = toStationSummary(
                core, serviceRows, chargingRows, priceRows, openingHours, evaluationTime
        );
        List<StationService> services = toStationServices(
                serviceRows, chargingRows, swapRows, priceRows, evaluationTime
        );

        return new StationDetail(
                summary,
                !openingHours.isEmpty(),
                openingHours,
                services,
                core.createdAt()
        );
    }

    public StationAvailability toStationAvailability(
            StationCoreRow core,
            List<StationServiceRow> serviceRows,
            List<ChargingCapabilityRow> chargingRows,
            List<SwapCapabilityRow> swapRows,
            Instant evaluationTime
    ) {
        Map<UUID, List<ChargingCapabilityRow>> chargingByService = chargingRows.stream()
                .collect(Collectors.groupingBy(ChargingCapabilityRow::stationServiceId));
        Map<UUID, List<SwapCapabilityRow>> swapByService = swapRows.stream()
                .collect(Collectors.groupingBy(SwapCapabilityRow::stationServiceId));

        List<StationServiceAvailability> serviceAvailabilities = new ArrayList<>(serviceRows.size());
        List<AvailabilityState> serviceStates = new ArrayList<>(serviceRows.size());

        for (StationServiceRow service : serviceRows) {
            StationServiceAvailability serviceAvailability = buildServiceAvailability(
                    service,
                    chargingByService.getOrDefault(service.serviceId(), List.of()),
                    swapByService.getOrDefault(service.serviceId(), List.of()),
                    evaluationTime
            );
            serviceAvailabilities.add(serviceAvailability);
            serviceStates.add(serviceAvailability.state());
        }

        AvailabilityState stationState = availabilityEvaluator.rollupStationState(core.status(), serviceStates);

        return new StationAvailability(
                core.id(),
                core.status(),
                stationState,
                serviceAvailabilities,
                evaluationTime
        );
    }

    private List<StationService> toStationServices(
            List<StationServiceRow> serviceRows,
            List<ChargingCapabilityRow> chargingRows,
            List<SwapCapabilityRow> swapRows,
            List<ServicePriceRow> priceRows,
            Instant evaluationTime
    ) {
        Map<UUID, List<ChargingCapabilityRow>> chargingByService = chargingRows.stream()
                .collect(Collectors.groupingBy(ChargingCapabilityRow::stationServiceId));
        Map<UUID, List<SwapCapabilityRow>> swapByService = swapRows.stream()
                .collect(Collectors.groupingBy(SwapCapabilityRow::stationServiceId));
        Map<UUID, List<ServicePriceRow>> pricesByService = priceRows.stream()
                .collect(Collectors.groupingBy(ServicePriceRow::stationServiceId));

        List<StationService> services = new ArrayList<>(serviceRows.size());
        for (StationServiceRow row : serviceRows) {
            List<ChargingCapability> chargingCapabilities = chargingByService
                    .getOrDefault(row.serviceId(), List.of())
                    .stream()
                    .map(cap -> toChargingCapability(cap, row.status(), evaluationTime))
                    .toList();
            List<BatterySwapCapability> swapCapabilities = swapByService
                    .getOrDefault(row.serviceId(), List.of())
                    .stream()
                    .map(cap -> toSwapCapability(cap, row.status(), evaluationTime))
                    .toList();
            List<ServicePrice> prices = pricesByService
                    .getOrDefault(row.serviceId(), List.of())
                    .stream()
                    .map(StationSummaryAssembler::toServicePrice)
                    .toList();

            services.add(new StationService(
                    row.serviceId(),
                    new OperatorSummary(row.operatorId(), row.operatorName()),
                    row.serviceType(),
                    row.status(),
                    row.statusUpdatedAt(),
                    chargingCapabilities,
                    swapCapabilities,
                    prices,
                    row.createdAt(),
                    row.updatedAt()
            ));
        }

        return List.copyOf(services);
    }

    private StationServiceAvailability buildServiceAvailability(
            StationServiceRow service,
            List<ChargingCapabilityRow> chargingRows,
            List<SwapCapabilityRow> swapRows,
            Instant evaluationTime
    ) {
        List<ChargingAvailabilityItem> chargingItems = new ArrayList<>(chargingRows.size());
        List<BatterySwapAvailabilityItem> swapItems = new ArrayList<>(swapRows.size());
        List<AvailabilityState> capabilityStates = new ArrayList<>(chargingRows.size() + swapRows.size());

        for (ChargingCapabilityRow cap : chargingRows) {
            AvailabilityFreshness freshness = availabilityEvaluator.evaluateFreshness(
                    cap.availabilityObservedAt(), evaluationTime
            );
            AvailabilityState state = availabilityEvaluator.evaluateCapabilityState(
                    service.status(), cap.operationalPortCount(), cap.availablePortCount(), freshness
            );
            chargingItems.add(new ChargingAvailabilityItem(
                    cap.id(),
                    cap.connectorCode(),
                    cap.maxPowerKw(),
                    cap.operationalPortCount(),
                    cap.availablePortCount(),
                    state,
                    freshness,
                    cap.availabilityObservedAt()
            ));
            capabilityStates.add(state);
        }

        for (SwapCapabilityRow cap : swapRows) {
            AvailabilityFreshness freshness = availabilityEvaluator.evaluateFreshness(
                    cap.availabilityObservedAt(), evaluationTime
            );
            AvailabilityState state = availabilityEvaluator.evaluateCapabilityState(
                    service.status(), cap.operationalSlotCount(), cap.readyBatteryCount(), freshness
            );
            swapItems.add(new BatterySwapAvailabilityItem(
                    cap.id(),
                    cap.compatibleBatteryType(),
                    cap.operationalSlotCount(),
                    cap.readyBatteryCount(),
                    state,
                    freshness,
                    cap.availabilityObservedAt()
            ));
            capabilityStates.add(state);
        }

        AvailabilityState serviceState = availabilityEvaluator.rollupServiceState(service.status(), capabilityStates);

        return new StationServiceAvailability(
                service.serviceId(),
                service.serviceType(),
                service.status(),
                serviceState,
                chargingItems,
                swapItems
        );
    }

    private ChargingCapability toChargingCapability(
            ChargingCapabilityRow row,
            StationServiceStatus serviceStatus,
            Instant evaluationTime
    ) {
        AvailabilityFreshness freshness = availabilityEvaluator.evaluateFreshness(
                row.availabilityObservedAt(), evaluationTime
        );
        AvailabilityState state = availabilityEvaluator.evaluateCapabilityState(
                serviceStatus, row.operationalPortCount(), row.availablePortCount(), freshness
        );
        ConnectorTypeSummary connector = row.connectorCode() != null
                ? new ConnectorTypeSummary(row.connectorCode(), row.connectorDisplayName())
                : null;

        return new ChargingCapability(
                row.id(),
                connector,
                row.currentType(),
                row.maxPowerKw(),
                row.totalChargerCount(),
                row.operationalChargerCount(),
                row.totalPortCount(),
                row.operationalPortCount(),
                row.availablePortCount(),
                state,
                freshness,
                row.availabilityObservedAt(),
                row.createdAt(),
                row.updatedAt()
        );
    }

    private BatterySwapCapability toSwapCapability(
            SwapCapabilityRow row,
            StationServiceStatus serviceStatus,
            Instant evaluationTime
    ) {
        AvailabilityFreshness freshness = availabilityEvaluator.evaluateFreshness(
                row.availabilityObservedAt(), evaluationTime
        );
        AvailabilityState state = availabilityEvaluator.evaluateCapabilityState(
                serviceStatus, row.operationalSlotCount(), row.readyBatteryCount(), freshness
        );

        return new BatterySwapCapability(
                row.id(),
                row.compatibleBatteryType(),
                row.batteryCapacityKwh(),
                row.totalCabinetCount(),
                row.operationalCabinetCount(),
                row.totalSlotCount(),
                row.operationalSlotCount(),
                row.readyBatteryCount(),
                state,
                freshness,
                row.availabilityObservedAt(),
                row.createdAt(),
                row.updatedAt()
        );
    }

    private static ServicePrice toServicePrice(ServicePriceRow row) {
        return new ServicePrice(
                row.id(),
                row.priceType(),
                new Money(row.amount(), row.currency()),
                row.startTime(),
                row.endTime(),
                row.description(),
                row.updatedAt()
        );
    }

    private static GeoPoint toGeoPoint(StationCoreRow core) {
        if (core.latitude() == null || core.longitude() == null) {
            return null;
        }

        return new GeoPoint(core.latitude().doubleValue(), core.longitude().doubleValue());
    }

    private static AdministrativeAreaSummary toAreaSummary(StationCoreRow core) {
        if (core.areaId() == null) {
            return null;
        }

        return new AdministrativeAreaSummary(
                core.areaId(),
                core.areaCode(),
                core.areaName(),
                core.areaCityName(),
                core.areaType()
        );
    }

    private static List<StationServiceType> extractDistinctServiceTypes(List<StationServiceRow> serviceRows) {
        if (serviceRows.isEmpty()) {
            return List.of();
        }

        Set<StationServiceType> types = EnumSet.noneOf(StationServiceType.class);
        for (StationServiceRow row : serviceRows) {
            types.add(row.serviceType());
        }

        return List.copyOf(types);
    }

    private static List<OperatorSummary> extractDistinctOperators(List<StationServiceRow> serviceRows) {
        Map<UUID, OperatorSummary> unique = new LinkedHashMap<>();
        for (StationServiceRow row : serviceRows) {
            unique.putIfAbsent(row.operatorId(), new OperatorSummary(row.operatorId(), row.operatorName()));
        }

        return unique.values().stream()
                .sorted(Comparator.comparing(OperatorSummary::name))
                .toList();
    }

    private static List<ConnectorTypeSummary> extractDistinctConnectors(List<ChargingCapabilityRow> chargingRows) {
        Map<String, ConnectorTypeSummary> unique = new LinkedHashMap<>();
        for (ChargingCapabilityRow row : chargingRows) {
            if (row.connectorCode() != null) {
                unique.putIfAbsent(
                        row.connectorCode(),
                        new ConnectorTypeSummary(row.connectorCode(), row.connectorDisplayName())
                );
            }
        }

        return unique.values().stream()
                .sorted(Comparator.comparing(ConnectorTypeSummary::displayName))
                .toList();
    }

    private static BigDecimal extractMaximumPowerKw(List<ChargingCapabilityRow> chargingRows) {
        return chargingRows.stream()
                .map(ChargingCapabilityRow::maxPowerKw)
                .filter(Objects::nonNull)
                .max(BigDecimal::compareTo)
                .orElse(null);
    }
}

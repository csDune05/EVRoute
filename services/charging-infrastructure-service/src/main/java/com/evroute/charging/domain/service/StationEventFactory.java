package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent.ChargingCapabilitySnapshot;
import com.evroute.charging.domain.event.StationProfileChangedEvent.OpeningPeriodSnapshot;
import com.evroute.charging.domain.event.StationProfileChangedEvent.PriceRuleSnapshot;
import com.evroute.charging.domain.event.StationProfileChangedEvent.ServiceProfileSnapshot;
import com.evroute.charging.domain.event.StationProfileChangedEvent.SwapCapabilitySnapshot;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.ServicePrice;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.ConnectorTypeSummary;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.BatterySwapAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.ChargingAvailabilityItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.projection.availability.StationServiceAvailability;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.model.valueobject.SwapCapabilityWriteSpec;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public class StationEventFactory {

    public static final String LOW_COORDINATE_CONFIDENCE_MARKER = "coordinate_confidence=LOW";

    public boolean hasLowCoordinateConfidence(String note) {
        return note != null && note.contains(LOW_COORDINATE_CONFIDENCE_MARKER);
    }

    public boolean hasInitialAvailability(StationWriteSpec spec) {
        if (spec == null) {
            return false;
        }

        for (StationServiceWriteSpec service : spec.services()) {
            for (ChargingCapabilityWriteSpec cap : service.chargingCapabilities()) {
                if (cap.availablePortCount() != null || cap.availabilityObservedAt() != null) {
                    return true;
                }
            }

            for (SwapCapabilityWriteSpec cap : service.swapCapabilities()) {
                if (cap.readyBatteryCount() != null || cap.availabilityObservedAt() != null) {
                    return true;
                }
            }
        }

        return false;
    }

    public StationProfileChangedEvent buildProfileChangedEvent(
            StationDetail detail,
            boolean coordinateConfidenceLow,
            StationProfileEventSourceAction sourceAction,
            Instant occurredAt
    ) {
        Objects.requireNonNull(detail, "detail must not be null");
        Objects.requireNonNull(sourceAction, "sourceAction must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        StationSummary summary = detail.summary();
        List<String> connectorCodes = summary.connectorTypes().stream()
                .map(ConnectorTypeSummary::code)
                .toList();
        List<ChargingCurrentType> currentTypes = extractDistinctCurrentTypes(detail.services());
        List<OpeningPeriodSnapshot> openingPeriods = flattenOpeningPeriods(detail.openingHours());
        List<ServiceProfileSnapshot> serviceSnapshots = detail.services().stream()
                .map(StationEventFactory::toServiceSnapshot)
                .toList();

        return new StationProfileChangedEvent(
                UUID.randomUUID(),
                StationProfileChangedEvent.EVENT_TYPE,
                StationProfileChangedEvent.SCHEMA_VERSION,
                occurredAt,
                summary.id(),
                sourceAction,
                summary.name(),
                summary.address(),
                summary.status(),
                summary.bookable(),
                summary.timezone(),
                summary.location(),
                coordinateConfidenceLow,
                summary.administrativeArea(),
                summary.serviceTypes(),
                connectorCodes,
                currentTypes,
                summary.maximumPowerKw(),
                detail.openingHoursKnown(),
                openingPeriods,
                serviceSnapshots,
                summary.updatedAt()
        );
    }

    public StationAvailabilityChangedEvent buildAvailabilityChangedEvent(
            StationAvailability availability,
            StationAvailabilityEventSourceAction sourceAction,
            Instant occurredAt
    ) {
        Objects.requireNonNull(availability, "availability must not be null");
        Objects.requireNonNull(sourceAction, "sourceAction must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        Integer totalOperationalPorts = null;
        Integer totalAvailablePorts = null;
        Integer totalOperationalSwapSlots = null;
        Integer totalReadyBatteries = null;
        Instant latestObservedAt = null;

        for (StationServiceAvailability service : availability.services()) {
            for (ChargingAvailabilityItem item : service.charging()) {
                totalOperationalPorts = addNullable(totalOperationalPorts, item.operationalPortCount());
                totalAvailablePorts = addNullable(totalAvailablePorts, item.availablePortCount());
                latestObservedAt = maxInstant(latestObservedAt, item.observedAt());
            }

            for (BatterySwapAvailabilityItem item : service.batterySwap()) {
                totalOperationalSwapSlots = addNullable(totalOperationalSwapSlots, item.operationalSlotCount());
                totalReadyBatteries = addNullable(totalReadyBatteries, item.readyBatteryCount());
                latestObservedAt = maxInstant(latestObservedAt, item.observedAt());
            }
        }

        return new StationAvailabilityChangedEvent(
                UUID.randomUUID(),
                StationAvailabilityChangedEvent.EVENT_TYPE,
                StationAvailabilityChangedEvent.SCHEMA_VERSION,
                occurredAt,
                availability.stationId(),
                sourceAction,
                availability.stationStatus(),
                availability.state(),
                totalOperationalPorts,
                totalAvailablePorts,
                totalOperationalSwapSlots,
                totalReadyBatteries,
                latestObservedAt,
                availability.services()
        );
    }

    private static List<ChargingCurrentType> extractDistinctCurrentTypes(List<StationService> services) {
        Set<ChargingCurrentType> types = new LinkedHashSet<>();
        for (StationService service : services) {
            for (ChargingCapability cap : service.chargingCapabilities()) {
                if (cap.currentType() != null) {
                    types.add(cap.currentType());
                }
            }
        }

        return List.copyOf(types);
    }

    private static List<OpeningPeriodSnapshot> flattenOpeningPeriods(List<DailyOpeningHours> openingHours) {
        List<OpeningPeriodSnapshot> flattened = new ArrayList<>();
        for (DailyOpeningHours daily : openingHours) {
            for (OpeningPeriod period : daily.periods()) {
                flattened.add(new OpeningPeriodSnapshot(
                        daily.dayOfWeek(),
                        period.periodNumber(),
                        period.type(),
                        period.opensAt(),
                        period.closesAt()
                ));
            }
        }

        return List.copyOf(flattened);
    }

    private static ServiceProfileSnapshot toServiceSnapshot(StationService service) {
        List<ChargingCapabilitySnapshot> charging = service.chargingCapabilities().stream()
                .map(cap -> new ChargingCapabilitySnapshot(
                        cap.id(),
                        cap.connectorType() != null ? cap.connectorType().code() : null,
                        cap.currentType(),
                        cap.maxPowerKw(),
                        cap.totalPortCount(),
                        cap.operationalPortCount()
                ))
                .toList();

        List<SwapCapabilitySnapshot> swaps = service.batterySwapCapabilities().stream()
                .map(StationEventFactory::toSwapSnapshot)
                .toList();

        List<PriceRuleSnapshot> prices = service.prices().stream()
                .map(StationEventFactory::toPriceSnapshot)
                .toList();

        return new ServiceProfileSnapshot(
                service.id(),
                service.operator().id(),
                service.operator().name(),
                service.serviceType(),
                service.status(),
                charging,
                swaps,
                prices
        );
    }

    private static SwapCapabilitySnapshot toSwapSnapshot(BatterySwapCapability cap) {
        return new SwapCapabilitySnapshot(
                cap.id(),
                cap.compatibleBatteryType(),
                cap.batteryCapacityKwh(),
                cap.totalSlotCount(),
                cap.operationalSlotCount()
        );
    }

    private static PriceRuleSnapshot toPriceSnapshot(ServicePrice price) {
        return new PriceRuleSnapshot(
                price.priceType(),
                price.money().amount(),
                price.money().currency(),
                price.startTime(),
                price.endTime()
        );
    }

    private static Integer addNullable(Integer sum, Integer value) {
        if (value == null) {
            return sum;
        }

        return sum == null ? value : sum + value;
    }

    private static Instant maxInstant(Instant current, Instant candidate) {
        if (candidate == null) {
            return current;
        }
        if (current == null || candidate.isAfter(current)) {
            return candidate;
        }

        return current;
    }
}

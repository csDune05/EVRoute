package com.evroute.charging.domain.service;

import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class AvailabilityEvaluator {

    private final Duration freshnessTtl;

    public AvailabilityEvaluator(Duration freshnessTtl) {
        Objects.requireNonNull(freshnessTtl, "freshnessTtl must not be null");
        if (freshnessTtl.isNegative() || freshnessTtl.isZero()) {
            throw new IllegalArgumentException("freshnessTtl must be positive");
        }

        this.freshnessTtl = freshnessTtl;
    }

    public AvailabilityFreshness evaluateFreshness(Instant observedAt, Instant evaluationTime) {
        Objects.requireNonNull(evaluationTime, "evaluationTime must not be null");
        if (observedAt == null) {
            return AvailabilityFreshness.UNKNOWN;
        }

        Instant cutoff = evaluationTime.minus(freshnessTtl);

        return !observedAt.isBefore(cutoff)
                ? AvailabilityFreshness.FRESH
                : AvailabilityFreshness.STALE;
    }

    public AvailabilityState evaluateCapabilityState(
            StationServiceStatus serviceStatus,
            Integer operationalCount,
            Integer availableCount,
            AvailabilityFreshness freshness
    ) {
        Objects.requireNonNull(freshness, "freshness must not be null");

        if (isServiceOutOfOrder(serviceStatus)) {
            return AvailabilityState.UNAVAILABLE;
        }
        if (operationalCount != null && operationalCount == 0) {
            return AvailabilityState.UNAVAILABLE;
        }
        if (freshness != AvailabilityFreshness.FRESH || availableCount == null) {
            return AvailabilityState.UNKNOWN;
        }

        return availableCount > 0 ? AvailabilityState.AVAILABLE : AvailabilityState.FULL;
    }

    public AvailabilityState rollupServiceState(
            StationServiceStatus serviceStatus,
            List<AvailabilityState> capabilityStates
    ) {
        if (isServiceOutOfOrder(serviceStatus)) {
            return AvailabilityState.UNAVAILABLE;
        }

        return aggregateStates(capabilityStates);
    }

    public AvailabilityState rollupStationState(
            StationStatus stationStatus,
            List<AvailabilityState> serviceStates
    ) {
        if (isStationClosedOrDown(stationStatus)) {
            return AvailabilityState.UNAVAILABLE;
        }

        return aggregateStates(serviceStates);
    }

    private static boolean isServiceOutOfOrder(StationServiceStatus status) {
        return status == StationServiceStatus.OUT_OF_SERVICE || status == StationServiceStatus.MAINTENANCE;
    }

    private static boolean isStationClosedOrDown(StationStatus status) {
        return status == StationStatus.INACTIVE
                || status == StationStatus.MAINTENANCE
                || status == StationStatus.TEMPORARILY_CLOSED;
    }

    private static AvailabilityState aggregateStates(List<AvailabilityState> states) {
        if (states == null || states.isEmpty()) {
            return AvailabilityState.UNKNOWN;
        }

        boolean anyFull = false;
        boolean anyUnknown = false;
        boolean allUnavailable = true;

        for (AvailabilityState state : states) {
            if (state == AvailabilityState.AVAILABLE) {
                return AvailabilityState.AVAILABLE;
            }
            if (state != AvailabilityState.UNAVAILABLE) {
                allUnavailable = false;
            }
            if (state == AvailabilityState.FULL) {
                anyFull = true;
            } else if (state == AvailabilityState.UNKNOWN) {
                anyUnknown = true;
            }
        }

        if (allUnavailable) {
            return AvailabilityState.UNAVAILABLE;
        }
        if (anyFull && !anyUnknown) {
            return AvailabilityState.FULL;
        }

        return AvailabilityState.UNKNOWN;
    }
}

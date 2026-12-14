package com.evroute.routing.domain.service;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.domain.enums.AvailabilityFreshness;
import com.evroute.routing.domain.enums.AvailabilityState;
import com.evroute.routing.domain.enums.OpeningStatus;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.model.projection.StationReadCandidate;
import com.evroute.routing.domain.model.valueobject.OpeningPeriodRule;
import com.evroute.routing.domain.model.valueobject.PriceRule;
import com.evroute.routing.domain.model.valueobject.ResolvedEffectivePrice;
import com.evroute.routing.domain.model.valueobject.StationCandidateFilter;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class StationReadModelEvaluator {

    private static final String PERIOD_OPEN_24H = "OPEN_24H";
    private static final String PERIOD_CLOSED = "CLOSED";
    private static final String PERIOD_INTERVAL = "INTERVAL";

    public OpeningStatus evaluateOpeningStatus(
            boolean openingHoursKnown,
            String timezone,
            List<OpeningPeriodRule> periods,
            Instant now
    ) {
        if (!openingHoursKnown || periods == null || periods.isEmpty()) {
            return OpeningStatus.UNKNOWN;
        }

        ZonedDateTime localNow = now.atZone(resolveZoneId(timezone));
        String todayCode = toDayCode(localNow.getDayOfWeek());
        String yesterdayCode = toDayCode(localNow.getDayOfWeek().minus(1));
        LocalTime currentTime = localNow.toLocalTime();

        List<OpeningPeriodRule> todayPeriods = periods.stream()
                .filter(p -> todayCode.equalsIgnoreCase(p.dayOfWeek()))
                .toList();

        for (OpeningPeriodRule period : todayPeriods) {
            if (PERIOD_OPEN_24H.equalsIgnoreCase(period.type())) {
                return OpeningStatus.OPEN;
            }
            if (PERIOD_INTERVAL.equalsIgnoreCase(period.type())
                    && isWithinSameDayInterval(currentTime, period.opensAt(), period.closesAt())) {
                return OpeningStatus.OPEN;
            }
        }

        for (OpeningPeriodRule period : periods) {
            if (yesterdayCode.equalsIgnoreCase(period.dayOfWeek())
                    && PERIOD_INTERVAL.equalsIgnoreCase(period.type())
                    && isWithinOvernightSpillover(currentTime, period.opensAt(), period.closesAt())) {
                return OpeningStatus.OPEN;
            }
        }

        boolean hasClosedOrIntervalRuleToday = todayPeriods.stream()
                .anyMatch(p -> PERIOD_CLOSED.equalsIgnoreCase(p.type())
                        || PERIOD_INTERVAL.equalsIgnoreCase(p.type()));

        return hasClosedOrIntervalRuleToday ? OpeningStatus.CLOSED : OpeningStatus.UNKNOWN;
    }

    public ResolvedEffectivePrice resolveEffectivePrice(
            List<PriceRule> priceRules,
            ServicePriceType preferredType,
            String timezone,
            Instant now
    ) {
        if (priceRules == null || priceRules.isEmpty()) {
            return null;
        }

        LocalTime localTime = now.atZone(resolveZoneId(timezone)).toLocalTime();
        List<PriceRule> activeRules = priceRules.stream()
                .filter(rule -> isPriceEffectiveAt(rule, localTime))
                .toList();
        if (activeRules.isEmpty()) {
            return null;
        }

        if (preferredType != null) {
            return activeRules.stream()
                    .filter(rule -> rule.priceType() == preferredType)
                    .min(Comparator.comparing(PriceRule::amount))
                    .map(rule -> new ResolvedEffectivePrice(rule.priceType(), rule.amount(), rule.currency()))
                    .orElse(null);
        }

        return activeRules.stream()
                .filter(rule -> rule.priceType() != ServicePriceType.IDLE_FEE)
                .min(Comparator.comparingInt((PriceRule r) -> primaryPriceRank(r.priceType()))
                        .thenComparing(PriceRule::amount))
                .map(rule -> new ResolvedEffectivePrice(rule.priceType(), rule.amount(), rule.currency()))
                .orElse(null);
    }

    public AvailabilityFreshness evaluateAvailabilityFreshness(
            Instant observedAt,
            Instant now,
            Duration freshnessTtl
    ) {
        if (observedAt == null) {
            return AvailabilityFreshness.UNKNOWN;
        }

        Instant expiresAt = observedAt.plus(freshnessTtl);

        return !expiresAt.isBefore(now) ? AvailabilityFreshness.FRESH : AvailabilityFreshness.STALE;
    }

    public AvailabilityState evaluateEffectiveAvailabilityState(
            AvailabilityState storedState,
            AvailabilityFreshness freshness
    ) {
        if (freshness != AvailabilityFreshness.FRESH || storedState == null) {
            return AvailabilityState.UNKNOWN;
        }

        return storedState;
    }

    public boolean matchesEvaluatedFilters(
            StationReadCandidate candidate,
            OpeningStatus openingStatus,
            ResolvedEffectivePrice effectivePrice,
            AvailabilityFreshness freshness,
            StationCandidateFilter filter
    ) {
        if (filter.openNow()) {
            boolean allowed = openingStatus == OpeningStatus.OPEN
                    || (openingStatus == OpeningStatus.UNKNOWN && filter.includeUnknownOpeningHours());
            if (!allowed) {
                return false;
            }
        }
        if (filter.priceType() != null) {
            if (effectivePrice == null || effectivePrice.priceType() != filter.priceType()) {
                return false;
            }
            if (filter.maxPriceAmount() != null
                    && effectivePrice.amount().compareTo(filter.maxPriceAmount()) > 0) {
                return false;
            }
        }
        if (filter.requireKnownAvailability() && freshness != AvailabilityFreshness.FRESH) {
            return false;
        }
        if (filter.minAvailablePorts() != null) {
            if (freshness != AvailabilityFreshness.FRESH) {
                return false;
            }
            int available = resolveKnownAvailableCapacity(candidate);
            if (available < filter.minAvailablePorts()) {
                return false;
            }
        }

        return true;
    }

    private static int resolveKnownAvailableCapacity(StationReadCandidate candidate) {
        Integer ports = candidate.totalAvailablePorts();
        Integer batteries = candidate.totalReadyBatteries();
        if (ports == null && batteries == null) {
            return -1;
        }

        return (ports != null ? ports : 0) + (batteries != null ? batteries : 0);
    }

    private static boolean isPriceEffectiveAt(PriceRule rule, LocalTime localTime) {
        LocalTime start = rule.startTime();
        LocalTime end = rule.endTime();
        if (start == null || end == null || start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !localTime.isBefore(start) && localTime.isBefore(end);
        }

        return !localTime.isBefore(start) || localTime.isBefore(end);
    }

    private static boolean isWithinSameDayInterval(LocalTime current, LocalTime opensAt, LocalTime closesAt) {
        if (opensAt == null || closesAt == null) {
            return false;
        }
        if (opensAt.isBefore(closesAt)) {
            return !current.isBefore(opensAt) && current.isBefore(closesAt);
        }

        return !current.isBefore(opensAt);
    }

    private static boolean isWithinOvernightSpillover(LocalTime current, LocalTime opensAt, LocalTime closesAt) {
        if (opensAt == null || closesAt == null) {
            return false;
        }

        return opensAt.isAfter(closesAt) && current.isBefore(closesAt);
    }

    private static int primaryPriceRank(ServicePriceType type) {
        return switch (type) {
            case PER_KWH -> 1;
            case PER_SWAP -> 2;
            case PER_MINUTE -> 3;
            case PER_SESSION -> 4;
            case IDLE_FEE -> 5;
        };
    }

    private static ZoneId resolveZoneId(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ZoneId.of(GeoConstants.DEFAULT_TIMEZONE);
        }

        try {
            return ZoneId.of(timezone.trim());
        } catch (Exception ignored) {
            return ZoneId.of(GeoConstants.DEFAULT_TIMEZONE);
        }
    }

    private static String toDayCode(DayOfWeek dayOfWeek) {
        return dayOfWeek.name().substring(0, 3).toUpperCase(Locale.ROOT);
    }
}

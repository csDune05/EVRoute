package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageMetadata;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.StationMapPin;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.domain.port.out.StationSearchPort;
import com.evroute.charging.domain.service.OpeningHoursEvaluator;
import com.evroute.charging.infrastructure.persistence.query.StationBatchQuery;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationSpatialQuery;
import com.evroute.charging.infrastructure.persistence.query.StationSpatialQuery.StationMapPinRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StationSearchPersistenceAdapter implements StationSearchPort {

    private final StationSpatialQuery stationSpatialQuery;
    private final StationBatchQuery stationBatchQuery;
    private final StationSummaryAssembler stationSummaryAssembler;
    private final OpeningHoursEvaluator openingHoursEvaluator;

    @Override
    public PageResult<StationSummary> searchStations(
            StationFilterCriteria criteria,
            StationSort sort,
            int page,
            int size,
            Instant evaluationTime
    ) {
        long totalElements = stationSpatialQuery.countStations(criteria, evaluationTime);
        PageMetadata metadata = PageMetadata.of(page, size, totalElements);
        if (totalElements == 0 || (long) page * size >= totalElements) {
            return new PageResult<>(List.of(), metadata);
        }

        List<StationCoreRow> coreRows = stationSpatialQuery.findStationsPage(
                criteria, sort, page, size, evaluationTime
        );
        if (coreRows.isEmpty()) {
            return new PageResult<>(List.of(), metadata);
        }

        List<StationSummary> summaries = assembleSummaries(coreRows, evaluationTime);

        return new PageResult<>(summaries, metadata);
    }

    @Override
    public StationMapPinResult findMapPins(
            StationFilterCriteria criteria,
            int limit,
            Instant evaluationTime
    ) {
        long totalElements = stationSpatialQuery.countMapPins(criteria, evaluationTime);
        if (totalElements == 0) {
            return new StationMapPinResult(List.of(), 0L, false);
        }

        List<StationMapPinRow> pinRows = stationSpatialQuery.findMapPins(criteria, limit, evaluationTime);
        if (pinRows.isEmpty()) {
            return new StationMapPinResult(List.of(), totalElements, totalElements > limit);
        }

        List<UUID> stationIds = pinRows.stream().map(StationMapPinRow::id).toList();
        Map<UUID, List<OpeningPeriodRow>> openingByStation = stationBatchQuery
                .findOpeningPeriodsByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(OpeningPeriodRow::stationId));

        List<StationMapPin> pins = new ArrayList<>(pinRows.size());
        for (StationMapPinRow row : pinRows) {
            List<DailyOpeningHours> schedule = stationSummaryAssembler.toDailyOpeningHours(
                    openingByStation.getOrDefault(row.id(), List.of())
            );
            OpeningStatus openingStatus = openingHoursEvaluator.evaluate(
                    schedule, row.timezone(), evaluationTime
            );
            pins.add(new StationMapPin(
                    row.id(),
                    row.name(),
                    new GeoPoint(row.latitude().doubleValue(), row.longitude().doubleValue()),
                    row.status(),
                    row.bookable(),
                    row.serviceTypes(),
                    row.maximumPowerKw(),
                    openingStatus
            ));
        }

        return new StationMapPinResult(pins, totalElements, totalElements > limit);
    }

    @Override
    public PageResult<NearbyStationSummary> findNearbyStations(
            GeoPoint origin,
            int radiusMeters,
            StationFilterCriteria criteria,
            int page,
            int size,
            Instant evaluationTime
    ) {
        long totalElements = stationSpatialQuery.countNearbyStations(
                origin, radiusMeters, criteria, evaluationTime
        );
        PageMetadata metadata = PageMetadata.of(page, size, totalElements);
        if (totalElements == 0 || (long) page * size >= totalElements) {
            return new PageResult<>(List.of(), metadata);
        }

        List<StationCoreRow> coreRows = stationSpatialQuery.findNearbyStationsPage(
                origin, radiusMeters, criteria, page, size, evaluationTime
        );
        if (coreRows.isEmpty()) {
            return new PageResult<>(List.of(), metadata);
        }

        List<StationSummary> summaries = assembleSummaries(coreRows, evaluationTime);
        List<NearbyStationSummary> nearbyItems = new ArrayList<>(summaries.size());

        for (int i = 0; i < summaries.size(); i++) {
            Double distance = coreRows.get(i).distanceMeters();
            nearbyItems.add(new NearbyStationSummary(summaries.get(i), distance != null ? distance : 0.0));
        }

        return new PageResult<>(nearbyItems, metadata);
    }

    private List<StationSummary> assembleSummaries(List<StationCoreRow> coreRows, Instant evaluationTime) {
        List<UUID> stationIds = coreRows.stream().map(StationCoreRow::id).toList();

        Map<UUID, List<StationServiceRow>> servicesByStation = stationBatchQuery
                .findServicesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(StationServiceRow::stationId));
        Map<UUID, List<ChargingCapabilityRow>> chargingByStation = stationBatchQuery
                .findChargingCapabilitiesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(ChargingCapabilityRow::stationId));
        Map<UUID, List<ServicePriceRow>> pricesByStation = stationBatchQuery
                .findPricesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(ServicePriceRow::stationId));
        Map<UUID, List<OpeningPeriodRow>> openingByStation = stationBatchQuery
                .findOpeningPeriodsByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(OpeningPeriodRow::stationId));

        List<StationSummary> summaries = new ArrayList<>(coreRows.size());
        for (StationCoreRow core : coreRows) {
            List<DailyOpeningHours> openingHours = stationSummaryAssembler.toDailyOpeningHours(
                    openingByStation.getOrDefault(core.id(), List.of())
            );
            summaries.add(stationSummaryAssembler.toStationSummary(
                    core,
                    servicesByStation.getOrDefault(core.id(), List.of()),
                    chargingByStation.getOrDefault(core.id(), List.of()),
                    pricesByStation.getOrDefault(core.id(), List.of()),
                    openingHours,
                    evaluationTime
            ));
        }

        return summaries;
    }
}

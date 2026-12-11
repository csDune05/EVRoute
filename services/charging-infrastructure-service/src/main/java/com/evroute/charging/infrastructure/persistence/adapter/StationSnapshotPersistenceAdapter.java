package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSnapshotBatchItem;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.port.out.StationSnapshotPort;
import com.evroute.charging.domain.service.StationEventFactory;
import com.evroute.charging.infrastructure.persistence.query.StationBatchQuery;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.SwapCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationSnapshotQuery;
import com.evroute.charging.infrastructure.persistence.query.StationSnapshotQuery.StationSnapshotCoreRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StationSnapshotPersistenceAdapter implements StationSnapshotPort {

    private final StationSnapshotQuery stationSnapshotQuery;
    private final StationBatchQuery stationBatchQuery;
    private final StationSummaryAssembler stationSummaryAssembler;
    private final StationEventFactory stationEventFactory;

    @Override
    public List<UUID> findStationIdsPage(Set<StationStatus> statuses, UUID afterStationId, int batchSize) {
        return stationSnapshotQuery.findStationIdsPage(statuses, afterStationId, batchSize);
    }

    @Override
    public List<StationSnapshotBatchItem> loadStationSnapshots(
            List<UUID> stationIds,
            boolean includeAvailability,
            Instant evaluationTime
    ) {
        if (stationIds == null || stationIds.isEmpty()) {
            return List.of();
        }

        List<StationSnapshotCoreRow> coreRows = stationSnapshotQuery.findStationCoresWithNoteByIds(stationIds);
        if (coreRows.isEmpty()) {
            return List.of();
        }

        Map<UUID, List<StationServiceRow>> servicesByStation = stationBatchQuery
                .findServicesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(StationServiceRow::stationId));

        Map<UUID, List<ChargingCapabilityRow>> chargingByStation = stationBatchQuery
                .findChargingCapabilitiesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(ChargingCapabilityRow::stationId));

        Map<UUID, List<SwapCapabilityRow>> swapsByStation = stationBatchQuery
                .findSwapCapabilitiesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(SwapCapabilityRow::stationId));

        Map<UUID, List<ServicePriceRow>> pricesByStation = stationBatchQuery
                .findPricesByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(ServicePriceRow::stationId));

        Map<UUID, List<OpeningPeriodRow>> openingByStation = stationBatchQuery
                .findOpeningPeriodsByStationIds(stationIds)
                .stream()
                .collect(Collectors.groupingBy(OpeningPeriodRow::stationId));

        List<StationSnapshotBatchItem> items = new ArrayList<>(coreRows.size());

        for (StationSnapshotCoreRow row : coreRows) {
            StationCoreRow core = row.core();
            UUID stationId = core.id();

            List<StationServiceRow> services = servicesByStation.getOrDefault(stationId, List.of());
            List<ChargingCapabilityRow> charging = chargingByStation.getOrDefault(stationId, List.of());
            List<SwapCapabilityRow> swaps = swapsByStation.getOrDefault(stationId, List.of());
            List<ServicePriceRow> prices = pricesByStation.getOrDefault(stationId, List.of());
            List<OpeningPeriodRow> opening = openingByStation.getOrDefault(stationId, List.of());

            StationDetail detail = stationSummaryAssembler.toStationDetail(
                    core, services, charging, swaps, prices, opening, evaluationTime
            );

            StationAvailability availability = includeAvailability
                    ? stationSummaryAssembler.toStationAvailability(core, services, charging, swaps, evaluationTime)
                    : null;
            boolean coordinateConfidenceLow = stationEventFactory.hasLowCoordinateConfidence(row.note());

            items.add(new StationSnapshotBatchItem(detail, availability, coordinateConfidenceLow));
        }

        return List.copyOf(items);
    }
}

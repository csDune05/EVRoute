package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.infrastructure.persistence.query.StationBatchQuery;
import com.evroute.charging.infrastructure.persistence.query.StationDetailQuery;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ChargingCapabilityRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.OpeningPeriodRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.ServicePriceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationCoreRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.StationServiceRow;
import com.evroute.charging.infrastructure.persistence.query.StationQueryRows.SwapCapabilityRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StationDetailPersistenceAdapter implements StationDetailPort {

    private final StationDetailQuery stationDetailQuery;
    private final StationBatchQuery stationBatchQuery;
    private final StationSummaryAssembler assembler;

    @Override
    public Optional<StationDetail> findStationDetailById(UUID stationId, Instant evaluationTime) {
        Optional<StationCoreRow> coreOpt = stationDetailQuery.findStationCoreById(stationId);
        if (coreOpt.isEmpty()) {
            return Optional.empty();
        }

        List<UUID> ids = List.of(stationId);
        List<StationServiceRow> services = stationBatchQuery.findServicesByStationIds(ids);
        List<ChargingCapabilityRow> charging = stationBatchQuery.findChargingCapabilitiesByStationIds(ids);
        List<SwapCapabilityRow> swaps = stationBatchQuery.findSwapCapabilitiesByStationIds(ids);
        List<ServicePriceRow> prices = stationBatchQuery.findPricesByStationIds(ids);
        List<OpeningPeriodRow> openingPeriods = stationBatchQuery.findOpeningPeriodsByStationIds(ids);

        return Optional.of(assembler.toStationDetail(
                coreOpt.get(), services, charging, swaps, prices, openingPeriods, evaluationTime
        ));
    }

    @Override
    public Optional<StationAvailability> findStationAvailabilityById(UUID stationId, Instant evaluationTime) {
        Optional<StationCoreRow> coreOpt = stationDetailQuery.findStationCoreById(stationId);
        if (coreOpt.isEmpty()) {
            return Optional.empty();
        }

        List<UUID> ids = List.of(stationId);
        List<StationServiceRow> services = stationBatchQuery.findServicesByStationIds(ids);
        List<ChargingCapabilityRow> charging = stationBatchQuery.findChargingCapabilitiesByStationIds(ids);
        List<SwapCapabilityRow> swaps = stationBatchQuery.findSwapCapabilitiesByStationIds(ids);

        return Optional.of(assembler.toStationAvailability(
                coreOpt.get(), services, charging, swaps, evaluationTime
        ));
    }
}

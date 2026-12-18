package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.GetStationBookingSnapshotUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.entity.BatterySwapCapability;
import com.evroute.charging.domain.model.entity.ChargingCapability;
import com.evroute.charging.domain.model.entity.StationService;
import com.evroute.charging.domain.model.projection.BookableCapabilitySnapshot;
import com.evroute.charging.domain.model.projection.PriceSummary;
import com.evroute.charging.domain.model.projection.StationBookingSnapshot;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.service.EffectivePriceResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetStationBookingSnapshotUseCaseImpl implements GetStationBookingSnapshotUseCase {

    private final StationDetailPort stationDetailPort;
    private final EffectivePriceResolver effectivePriceResolver;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StationBookingSnapshot execute(UUID stationId) {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }

        Instant now = Instant.now(clock);
        StationDetail detail = stationDetailPort.findStationDetailById(stationId, now)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        StationSummary summary = detail.summary();
        List<BookableCapabilitySnapshot> capabilities = flattenCapabilities(detail, summary.timezone(), now);

        return new StationBookingSnapshot(
                summary.id(),
                summary.name(),
                summary.address(),
                summary.status(),
                summary.bookable(),
                summary.timezone(),
                capabilities
        );
    }

    private List<BookableCapabilitySnapshot> flattenCapabilities(
            StationDetail detail,
            String timezone,
            Instant evaluationTime
    ) {
        List<BookableCapabilitySnapshot> result = new ArrayList<>();

        for (StationService service : detail.services()) {
            List<PriceSummary> effectivePrices = effectivePriceResolver.summarizeEffectivePrices(
                    service.prices(),
                    timezone,
                    evaluationTime
            );
            PriceSummary primaryPrice = effectivePrices.isEmpty() ? null : effectivePrices.getFirst();

            for (ChargingCapability cap : service.chargingCapabilities()) {
                result.add(new BookableCapabilitySnapshot(
                        cap.id(),
                        service.id(),
                        service.serviceType(),
                        service.status(),
                        cap.connectorType() != null ? cap.connectorType().code() : null,
                        cap.currentType(),
                        cap.maxPowerKw(),
                        null,
                        cap.totalPortCount(),
                        cap.operationalPortCount(),
                        cap.availablePortCount(),
                        primaryPrice != null ? primaryPrice.priceType() : null,
                        primaryPrice != null ? primaryPrice.money().amount() : null,
                        primaryPrice != null ? primaryPrice.money().currency() : null
                ));
            }

            for (BatterySwapCapability cap : service.batterySwapCapabilities()) {
                result.add(new BookableCapabilitySnapshot(
                        cap.id(),
                        service.id(),
                        service.serviceType(),
                        service.status(),
                        null,
                        null,
                        null,
                        cap.compatibleBatteryType(),
                        cap.totalSlotCount(),
                        cap.operationalSlotCount(),
                        cap.readyBatteryCount(),
                        primaryPrice != null ? primaryPrice.priceType() : null,
                        primaryPrice != null ? primaryPrice.money().amount() : null,
                        primaryPrice != null ? primaryPrice.money().currency() : null
                ));
            }
        }

        return List.copyOf(result);
    }
}

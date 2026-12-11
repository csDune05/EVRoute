package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.DeactivateStationUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.StationProfileEventSourceAction;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.domain.port.out.StationWritePort;
import com.evroute.charging.domain.service.StationEventFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeactivateStationUseCaseImpl implements DeactivateStationUseCase {

    private final StationWritePort stationWritePort;
    private final StationDetailPort stationDetailPort;
    private final StationEventFactory stationEventFactory;
    private final StationEventPublisherPort stationEventPublisherPort;
    private final Clock clock;

    @Override
    @Transactional
    public void execute(UUID stationId) {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }

        Instant now = Instant.now(clock);
        boolean deactivated = stationWritePort.deactivateStation(stationId, now);
        if (!deactivated) {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }

        StationDetail detail = stationDetailPort.findStationDetailById(stationId, now)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        boolean lowConfidence = stationWritePort.isCoordinateConfidenceLow(stationId);
        StationProfileChangedEvent event = stationEventFactory.buildProfileChangedEvent(
                detail,
                lowConfidence,
                StationProfileEventSourceAction.DEACTIVATED,
                now
        );
        stationEventPublisherPort.publishStationProfileChanged(event);
    }
}

package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.UpdateStationAvailabilityCommand;
import com.evroute.charging.application.usecase.UpdateStationAvailabilityUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.StationAvailabilityEventSourceAction;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import com.evroute.charging.domain.port.out.StationWritePort;
import com.evroute.charging.domain.service.StationEventFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UpdateStationAvailabilityUseCaseImpl implements UpdateStationAvailabilityUseCase {

    private final StationWritePort stationWritePort;
    private final StationDetailPort stationDetailPort;
    private final StationEventFactory stationEventFactory;
    private final StationEventPublisherPort stationEventPublisherPort;
    private final Clock clock;

    @Override
    @Transactional
    public StationAvailability execute(UpdateStationAvailabilityCommand command) {
        if (command == null) {
            throw DomainException.invalidField("availability", "nội dung cập nhật khả dụng không được để trống");
        }

        Instant now = Instant.now(clock);
        boolean updated = stationWritePort.updateStationAvailability(command.stationId(), command.patch(), now);
        if (!updated) {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }

        StationAvailability availability = stationDetailPort.findStationAvailabilityById(command.stationId(), now)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        StationAvailabilityChangedEvent event = stationEventFactory.buildAvailabilityChangedEvent(
                availability,
                StationAvailabilityEventSourceAction.AVAILABILITY_UPDATED,
                now
        );
        stationEventPublisherPort.publishStationAvailabilityChanged(event);

        return availability;
    }
}

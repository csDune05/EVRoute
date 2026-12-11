package com.evroute.charging.infrastructure.messaging;

import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;
import com.evroute.charging.domain.port.out.StationEventPublisherPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LoggingStationEventPublisherAdapter implements StationEventPublisherPort {

    @Override
    public void publishStationProfileChanged(StationProfileChangedEvent event) {
        log.info(
                "Domain event emitted [type={}, action={}, stationId={}, eventId={}, status={}]",
                event.eventType(),
                event.sourceAction(),
                event.stationId(),
                event.eventId(),
                event.status()
        );
    }

    @Override
    public void publishStationAvailabilityChanged(StationAvailabilityChangedEvent event) {
        log.info(
                "Domain event emitted [type={}, action={}, stationId={}, eventId={}, state={}, availablePorts={}, readyBatteries={}]",
                event.eventType(),
                event.sourceAction(),
                event.stationId(),
                event.eventId(),
                event.overallState(),
                event.totalAvailablePorts(),
                event.totalReadyBatteries()
        );
    }
}

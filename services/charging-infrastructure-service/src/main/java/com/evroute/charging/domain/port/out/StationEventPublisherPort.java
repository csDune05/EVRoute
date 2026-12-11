package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;

public interface StationEventPublisherPort {

    void publishStationProfileChanged(StationProfileChangedEvent event);

    void publishStationAvailabilityChanged(StationAvailabilityChangedEvent event);
}

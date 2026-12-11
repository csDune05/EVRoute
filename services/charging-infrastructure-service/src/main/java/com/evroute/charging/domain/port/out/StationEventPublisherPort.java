package com.evroute.charging.domain.port.out;

import com.evroute.charging.domain.event.StationAvailabilityChangedEvent;
import com.evroute.charging.domain.event.StationProfileChangedEvent;

import java.util.List;

public interface StationEventPublisherPort {

    void publishStationProfileChanged(StationProfileChangedEvent event);

    void publishStationAvailabilityChanged(StationAvailabilityChangedEvent event);

    default void publishStationProfileChangedBatch(List<StationProfileChangedEvent> events) {
        for (StationProfileChangedEvent event : events) {
            publishStationProfileChanged(event);
        }
    }

    default void publishStationAvailabilityChangedBatch(List<StationAvailabilityChangedEvent> events) {
        for (StationAvailabilityChangedEvent event : events) {
            publishStationAvailabilityChanged(event);
        }
    }
}

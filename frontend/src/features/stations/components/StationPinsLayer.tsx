import { memo } from 'react';
import { CircleMarker, Tooltip } from 'react-leaflet';

import { getStationPinStyle } from '@/features/stations/components/stationPinStyle';
import type { StationMapPin } from '@/features/stations/types/station.types';
import { geoPointToLatLng } from '@/shared/lib/geo';

export interface StationPinsLayerProps {
  pins: StationMapPin[];
  selectedStationId: string | null;
  onSelectPin: (pin: StationMapPin) => void;
}

export const StationPinsLayer = memo(function StationPinsLayer({
  pins,
  selectedStationId,
  onSelectPin,
}: StationPinsLayerProps) {
  return (
    <>
      {pins.map((pin) => {
        const isSelected = pin.id === selectedStationId;
        const style = getStationPinStyle(pin, isSelected);
        const center = geoPointToLatLng(pin.location);

        return (
          <CircleMarker
            key={pin.id}
            center={center}
            radius={isSelected ? 10 : 6.5}
            pathOptions={{
              color: style.strokeColor,
              weight: isSelected ? 3 : 2,
              fillColor: style.fillColor,
              fillOpacity: style.fillOpacity,
            }}
            eventHandlers={{
              click: (event) => {
                event.originalEvent.stopPropagation();
                onSelectPin(pin);
              },
            }}
          >
            <Tooltip direction="top" offset={[0, -8]} opacity={0.96}>
              <span className="text-xs font-semibold text-ink-primary">{pin.name}</span>
            </Tooltip>
          </CircleMarker>
        );
      })}
    </>
  );
});

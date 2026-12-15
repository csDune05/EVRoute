import { Crosshair, Landmark, LocateFixed, MapPin, X } from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';

import { useStationSearch } from '@/features/stations';
import type { StationSummary } from '@/features/stations';
import { HANOI_LANDMARKS, SEARCH_DEBOUNCE_MS } from '@/shared/constants/hanoiMap';
import { useDebouncedValue } from '@/shared/hooks/useDebouncedValue';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';
import type { MapLocationPoint } from '@/shared/map';

export interface LocationFieldInputProps {
  placeholder: string;
  ariaLabel: string;
  value: MapLocationPoint | null;
  onChange: (next: MapLocationPoint | null) => void;
  onPickOnMap: () => void;
  showCurrentLocation?: boolean;
}

export function LocationFieldInput({
  placeholder,
  ariaLabel,
  value,
  onChange,
  onPickOnMap,
  showCurrentLocation = true,
}: LocationFieldInputProps) {
  const { userLocation, requestAndFocusUserLocation } = useMapState();

  const [isOpen, setIsOpen] = useState(false);
  const [draft, setDraft] = useState<{ syncedLabel: string; text: string }>({
    syncedLabel: value?.label ?? '',
    text: value?.label ?? '',
  });
  const wrapperRef = useRef<HTMLDivElement | null>(null);

  const syncedLabel = value?.label ?? '';
  const inputText = draft.syncedLabel === syncedLabel ? draft.text : syncedLabel;
  const setInputText = (text: string) => setDraft({ syncedLabel, text });

  const trimmedQuery = inputText.trim();
  const debouncedQuery = useDebouncedValue(trimmedQuery, SEARCH_DEBOUNCE_MS);
  const isUserTypingCustomText = isOpen && debouncedQuery.length >= 2 && debouncedQuery !== syncedLabel;

  const stationSearchQuery = useStationSearch(
    { q: debouncedQuery, page: 0, size: 5 },
    isUserTypingCustomText,
  );

  const matchingLandmarks = useMemo(() => {
    const normalized = trimmedQuery.toLowerCase();
    if (!normalized || trimmedQuery === syncedLabel) {
      return HANOI_LANDMARKS;
    }

    return HANOI_LANDMARKS.filter((item) => item.label.toLowerCase().includes(normalized));
  }, [syncedLabel, trimmedQuery]);

  useEffect(() => {
    const handleOutside = (event: MouseEvent) => {
      if (wrapperRef.current && !wrapperRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handleOutside);

    return () => {
      document.removeEventListener('mousedown', handleOutside);
    };
  }, []);

  const handleUseCurrentLocation = async () => {
    setIsOpen(false);
    if (userLocation) {
      onChange({ ...userLocation, label: 'Vị trí hiện tại của bạn' });

      return;
    }

    const point = await requestAndFocusUserLocation();
    if (point) {
      onChange({ ...point, label: 'Vị trí hiện tại của bạn' });
    }
  };

  const handleSelectStation = (station: StationSummary) => {
    if (!station.location) {
      return;
    }

    onChange({
      latitude: station.location.latitude,
      longitude: station.location.longitude,
      label: station.name,
      stationId: station.id,
    });
    setIsOpen(false);
  };

  return (
    <div ref={wrapperRef} className="relative flex-1 min-w-0">
      <div
        className={cn(
          'flex items-center gap-1.5 min-h-10 rounded-xl border bg-canvas px-2.5 transition-colors',
          'focus-within:border-brand focus-within:bg-surface focus-within:ring-2 focus-within:ring-brand/20',
          'border-border',
        )}
      >
        <input
          type="text"
          value={inputText}
          onFocus={() => setIsOpen(true)}
          onChange={(event) => {
            setInputText(event.target.value);
            setIsOpen(true);
          }}
          placeholder={placeholder}
          aria-label={ariaLabel}
          className="w-full min-w-0 bg-transparent text-[13.5px] lg:text-sm text-ink-primary placeholder:text-ink-muted focus:outline-none"
        />

        {inputText && (
          <button
            type="button"
            onClick={() => {
              setInputText('');
              onChange(null);
            }}
            aria-label={`Xóa ${ariaLabel.toLowerCase()}`}
            className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        )}
      </div>

      {isOpen && (
        <div className="absolute left-0 right-0 top-[calc(100%+6px)] z-50 max-h-64 overflow-y-auto rounded-xl border border-border bg-surface shadow-xl">
          {showCurrentLocation && (
            <button
              type="button"
              onClick={() => void handleUseCurrentLocation()}
              className="flex w-full items-center gap-2.5 border-b border-border/70 px-3 py-2.5 text-left text-xs font-medium text-user-location hover:bg-user-location-soft/60 cursor-pointer"
            >
              <LocateFixed className="h-4 w-4 shrink-0" aria-hidden="true" />
              <span>Vị trí hiện tại của bạn</span>
            </button>
          )}

          <button
            type="button"
            onClick={() => {
              setIsOpen(false);
              onPickOnMap();
            }}
            className="flex w-full items-center gap-2.5 border-b border-border/70 px-3 py-2.5 text-left text-xs font-medium text-brand hover:bg-brand-soft/60 cursor-pointer"
          >
            <Crosshair className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>Chọn trực tiếp trên bản đồ</span>
          </button>

          {isUserTypingCustomText && stationSearchQuery.data && stationSearchQuery.data.items.length > 0 && (
            <div className="border-b border-border/70">
              <p className="px-3 pt-2 pb-1 ev-caption uppercase tracking-wide">Trạm sạc EVRoute</p>
              {stationSearchQuery.data.items.map((station) => (
                <button
                  key={station.id}
                  type="button"
                  onClick={() => handleSelectStation(station)}
                  className="flex w-full items-start gap-2.5 px-3 py-2 text-left hover:bg-surface-subtle cursor-pointer"
                >
                  <MapPin className="mt-0.5 h-3.5 w-3.5 shrink-0 text-brand" aria-hidden="true" />
                  <div className="min-w-0 flex-1">
                    <p className="ev-title-card truncate">{station.name}</p>
                    <p className="ev-caption truncate">{station.address}</p>
                  </div>
                </button>
              ))}
            </div>
          )}

          {matchingLandmarks.length > 0 && (
            <div>
              <p className="px-3 pt-2 pb-1 ev-caption uppercase tracking-wide">Địa điểm Hà Nội</p>
              {matchingLandmarks.map((landmark) => (
                <button
                  key={landmark.label}
                  type="button"
                  onClick={() => {
                    onChange({ ...landmark.point, label: landmark.label });
                    setIsOpen(false);
                  }}
                  className="flex w-full items-center gap-2.5 px-3 py-2 text-left text-xs text-ink-primary hover:bg-surface-subtle cursor-pointer"
                >
                  <Landmark className="h-3.5 w-3.5 shrink-0 text-ink-muted" aria-hidden="true" />
                  <span className="truncate font-medium">{landmark.label}</span>
                </button>
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

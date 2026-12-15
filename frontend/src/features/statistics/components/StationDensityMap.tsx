import { Layers } from 'lucide-react';
import { useState } from 'react';
import { CircleMarker, MapContainer, TileLayer, Tooltip } from 'react-leaflet';

import { useStationDensity } from '@/features/statistics/hooks/useStationStatistics';
import type { StatisticsFilterParams } from '@/features/statistics/types/statistics.types';
import {
  computeDensityRadius,
  getDensityFillColor,
} from '@/features/statistics/utils/statisticsHelpers';
import { Card, ErrorBanner, Skeleton } from '@/shared/components/ui';
import {
  HANOI_CENTER,
  MAP_TILE_ATTRIBUTION,
  MAP_TILE_MAX_NATIVE_ZOOM,
  MAP_TILE_URL,
} from '@/shared/constants/hanoiMap';
import { cn } from '@/shared/lib/cn';
import { formatDistance } from '@/shared/lib/formatters';
import { geoPointToLatLng } from '@/shared/lib/geo';

const HANOI_DENSITY_BBOX = '105.45,20.65,106.05,21.38';
const CELL_SIZE_OPTIONS = [500, 1_000, 2_000, 5_000] as const;

export interface StationDensityMapProps {
  filters: StatisticsFilterParams;
}

export function StationDensityMap({ filters }: StationDensityMapProps) {
  const [cellSizeMeters, setCellSizeMeters] = useState<number>(1_000);

  const densityQuery = useStationDensity({
    ...filters,
    bbox: HANOI_DENSITY_BBOX,
    cellSizeMeters,
  });

  const cells = densityQuery.data?.cells ?? [];
  const maxCount = densityQuery.data?.maximumStationCount ?? 0;

  return (
    <Card className="space-y-3.5">
      <div className="flex flex-col gap-2.5 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-start gap-2.5">
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-soft text-brand">
            <Layers className="h-4.5 w-4.5" aria-hidden="true" />
          </span>
          <div>
            <h2 className="ev-title-section">Bản đồ mật độ trạm sạc Hà Nội</h2>
            <p className="ev-meta mt-0.5 tabular-nums">
              {densityQuery.data
                ? `${cells.length} ô lưới có trạm · Cao nhất ${maxCount} trạm/ô (${formatDistance(cellSizeMeters)})`
                : 'Phân bố mật độ trạm sạc theo lưới không gian PostGIS'}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1 self-start sm:self-auto rounded-xl border border-border bg-surface-subtle p-1">
          {CELL_SIZE_OPTIONS.map((size) => {
            const active = cellSizeMeters === size;

            return (
              <button
                key={size}
                type="button"
                onClick={() => setCellSizeMeters(size)}
                className={cn(
                  'h-7 rounded-lg px-2.5 text-xs font-semibold tabular-nums whitespace-nowrap transition-all cursor-pointer',
                  active
                    ? 'bg-surface text-brand shadow-xs'
                    : 'text-ink-secondary hover:text-ink-primary',
                )}
              >
                {formatDistance(size)}
              </button>
            );
          })}
        </div>
      </div>

      {densityQuery.isError ? (
        <ErrorBanner
          error={densityQuery.error}
          onRetry={() => {
            void densityQuery.refetch();
          }}
        />
      ) : densityQuery.isLoading ? (
        <Skeleton className="h-[360px] w-full rounded-xl" />
      ) : (
        <div className="space-y-2.5">
          <div className="relative h-[340px] sm:h-[400px] w-full overflow-hidden rounded-xl border border-border">
            <MapContainer
              center={geoPointToLatLng(HANOI_CENTER)}
              zoom={11}
              minZoom={9}
              maxZoom={16}
              preferCanvas
              className="h-full w-full z-0"
            >
              <TileLayer
                url={MAP_TILE_URL}
                attribution={MAP_TILE_ATTRIBUTION}
                maxNativeZoom={MAP_TILE_MAX_NATIVE_ZOOM}
                maxZoom={16}
              />

              {cells.map((cell) => {
                const fillColor = getDensityFillColor(cell.stationCount, maxCount);

                return (
                  <CircleMarker
                    key={cell.cellId}
                    center={geoPointToLatLng(cell.center)}
                    radius={computeDensityRadius(cell.stationCount, maxCount)}
                    pathOptions={{
                      color: '#ffffff',
                      weight: 1.5,
                      fillColor,
                      fillOpacity: 0.72,
                    }}
                  >
                    <Tooltip direction="top" offset={[0, -6]} opacity={0.96}>
                      <span className="text-xs font-semibold text-ink-primary tabular-nums">
                        {cell.stationCount} trạm trong ô ~{formatDistance(cellSizeMeters)}
                      </span>
                    </Tooltip>
                  </CircleMarker>
                );
              })}
            </MapContainer>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-ink-secondary">
            <div className="flex flex-wrap items-center gap-3">
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-brand" />
                Mật độ thấp
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-route" />
                Trung bình
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-status-warn" />
                Cao
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-status-danger" />
                Tập trung dày đặc
              </span>
            </div>
            <span className="ev-caption">
              Chạm hoặc di chuột lên các vòng tròn để xem số trạm trong từng ô lưới.
            </span>
          </div>
        </div>
      )}
    </Card>
  );
}

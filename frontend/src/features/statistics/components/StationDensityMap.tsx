import { CircleDot, Flame, MapPin } from 'lucide-react';
import { useState } from 'react';
import { CircleMarker, MapContainer, TileLayer, Tooltip } from 'react-leaflet';

import { HeatmapCanvasLayer } from '@/features/statistics/components/HeatmapCanvasLayer';
import { useStationDensity } from '@/features/statistics/hooks/useStationStatistics';
import type {
  StationDensityCell,
  StatisticsFilterParams,
} from '@/features/statistics/types/statistics.types';
import { HEATMAP_GRADIENT_CSS } from '@/features/statistics/utils/heatmapPalette';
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

type DensityDisplayMode = 'heatmap' | 'points';

export interface StationDensityMapProps {
  filters: StatisticsFilterParams;
}

export function StationDensityMap({ filters }: StationDensityMapProps) {
  const [cellSizeMeters, setCellSizeMeters] = useState<number>(1_000);
  const [displayMode, setDisplayMode] = useState<DensityDisplayMode>('heatmap');
  const [inspectedCell, setInspectedCell] = useState<StationDensityCell | null>(null);

  const densityQuery = useStationDensity({
    ...filters,
    bbox: HANOI_DENSITY_BBOX,
    cellSizeMeters,
  });

  const cells = densityQuery.data?.cells ?? [];
  const maxCount = densityQuery.data?.maximumStationCount ?? 0;

  return (
    <Card className="space-y-3.5">
      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div className="flex items-start gap-2.5">
          <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-soft text-brand">
            <Flame className="h-4.5 w-4.5" aria-hidden="true" />
          </span>
          <div>
            <h2 className="ev-title-section">Bản đồ nhiệt mật độ trạm sạc Hà Nội</h2>
            <p className="ev-meta mt-0.5 tabular-nums">
              {densityQuery.data
                ? `${cells.length} vùng lưới có trạm · Điểm nóng nhất ${maxCount} trạm/ô (${formatDistance(cellSizeMeters)})`
                : 'Phân bố mật độ trạm sạc theo lưới không gian PostGIS'}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 self-start lg:self-auto">
          {/* Chuyển đổi chế độ hiển thị Heatmap / Điểm lưới */}
          <div
            role="group"
            aria-label="Chế độ hiển thị mật độ"
            className="flex items-center gap-1 rounded-xl border border-border bg-surface-subtle p-1"
          >
            <button
              type="button"
              onClick={() => setDisplayMode('heatmap')}
              className={cn(
                'inline-flex h-7 items-center gap-1.5 rounded-lg px-2.5 text-xs font-semibold whitespace-nowrap transition-all cursor-pointer',
                displayMode === 'heatmap'
                  ? 'bg-surface text-brand shadow-xs'
                  : 'text-ink-secondary hover:text-ink-primary',
              )}
            >
              <Flame className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Bản đồ nhiệt</span>
            </button>
            <button
              type="button"
              onClick={() => {
                setInspectedCell(null);
                setDisplayMode('points');
              }}
              className={cn(
                'inline-flex h-7 items-center gap-1.5 rounded-lg px-2.5 text-xs font-semibold whitespace-nowrap transition-all cursor-pointer',
                displayMode === 'points'
                  ? 'bg-surface text-brand shadow-xs'
                  : 'text-ink-secondary hover:text-ink-primary',
              )}
            >
              <CircleDot className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Điểm lưới</span>
            </button>
          </div>

          {/* Kích thước ô lưới PostGIS */}
          <div
            role="group"
            aria-label="Độ phân giải ô lưới"
            className="flex items-center gap-1 rounded-xl border border-border bg-surface-subtle p-1"
          >
            {CELL_SIZE_OPTIONS.map((size) => {
              const active = cellSizeMeters === size;

              return (
                <button
                  key={size}
                  type="button"
                  onClick={() => {
                    setInspectedCell(null);
                    setCellSizeMeters(size);
                  }}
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
      </div>

      {densityQuery.isError ? (
        <ErrorBanner
          error={densityQuery.error}
          onRetry={() => {
            void densityQuery.refetch();
          }}
        />
      ) : densityQuery.isLoading ? (
        <Skeleton className="h-[380px] sm:h-[440px] w-full rounded-xl" />
      ) : (
        <div className="space-y-3">
          <div
            className={cn(
              'relative h-[360px] sm:h-[440px] w-full overflow-hidden rounded-xl border border-border',
              displayMode === 'heatmap' && '[&_.leaflet-tile-pane]:saturate-[0.72] [&_.leaflet-tile-pane]:contrast-[0.95]',
            )}
          >
            <MapContainer
              center={geoPointToLatLng(HANOI_CENTER)}
              zoom={11}
              minZoom={9}
              maxZoom={16}
              className="h-full w-full z-0"
            >
              <TileLayer
                url={MAP_TILE_URL}
                attribution={MAP_TILE_ATTRIBUTION}
                maxNativeZoom={MAP_TILE_MAX_NATIVE_ZOOM}
                maxZoom={16}
              />

              {displayMode === 'heatmap' ? (
                <>
                  <HeatmapCanvasLayer
                    cells={cells}
                    maxStationCount={maxCount}
                    cellSizeMeters={cellSizeMeters}
                    onInspectCell={setInspectedCell}
                  />

                  {inspectedCell && (
                    <CircleMarker
                      center={geoPointToLatLng(inspectedCell.center)}
                      radius={10}
                      interactive={false}
                      pathOptions={{
                        color: '#ffffff',
                        weight: 2.5,
                        fillColor: getDensityFillColor(inspectedCell.stationCount, maxCount),
                        fillOpacity: 0.9,
                      }}
                    />
                  )}
                </>
              ) : (
                cells.map((cell) => {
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
                })
              )}
            </MapContainer>

            {/* Thẻ đọc thông số điểm nhiệt đang trỏ / chạm */}
            {displayMode === 'heatmap' && (
              <div className="pointer-events-none absolute top-3 right-3 z-10 max-w-[240px]">
                {inspectedCell ? (
                  <div className="rounded-xl border border-border/90 bg-surface/95 px-3 py-2 shadow-lg backdrop-blur-md">
                    <div className="flex items-center gap-1.5 text-xs font-bold text-ink-primary tabular-nums">
                      <span
                        className="h-2.5 w-2.5 shrink-0 rounded-full"
                        style={{
                          backgroundColor: getDensityFillColor(
                            inspectedCell.stationCount,
                            maxCount,
                          ),
                        }}
                      />
                      <span>{inspectedCell.stationCount} trạm sạc</span>
                      <span className="text-[11px] font-medium text-ink-muted">
                        / ô ~{formatDistance(cellSizeMeters)}
                      </span>
                    </div>
                    <p className="mt-0.5 flex items-center gap-1 text-[11px] text-ink-secondary tabular-nums">
                      <MapPin className="h-3 w-3 shrink-0 text-ink-muted" aria-hidden="true" />
                      <span>
                        {inspectedCell.center.latitude.toFixed(4)},{' '}
                        {inspectedCell.center.longitude.toFixed(4)}
                      </span>
                    </p>
                  </div>
                ) : (
                  <div className="hidden sm:block rounded-xl border border-border/70 bg-surface/85 px-2.5 py-1.5 text-[11px] text-ink-secondary shadow-xs backdrop-blur-sm">
                    Di chuột hoặc chạm vùng màu để xem số trạm
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Thang đo mật độ nhiệt liên tục */}
          {displayMode === 'heatmap' ? (
            <div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-center gap-2.5 text-xs text-ink-secondary">
                <span className="shrink-0 font-medium">Thưa</span>
                <div className="flex flex-col gap-1 w-44 sm:w-56">
                  <div
                    aria-label="Thang màu mật độ từ thưa đến dày đặc"
                    className="h-2.5 w-full rounded-full border border-border/60"
                    style={{ background: HEATMAP_GRADIENT_CSS }}
                  />
                  <div className="flex items-center justify-between text-[10px] text-ink-muted tabular-nums">
                    <span>1</span>
                    <span>{maxCount > 2 ? Math.round(maxCount / 2) : ''}</span>
                    <span>{maxCount > 0 ? `${maxCount} trạm/ô` : '—'}</span>
                  </div>
                </div>
                <span className="shrink-0 font-medium text-status-danger">Dày đặc</span>
              </div>

              <span className="ev-caption">
                Vùng cam–đỏ thể hiện cụm tập trung nhiều trạm sạc; phóng to để xem chi tiết từng quận.
              </span>
            </div>
          ) : (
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
          )}
        </div>
      )}
    </Card>
  );
}

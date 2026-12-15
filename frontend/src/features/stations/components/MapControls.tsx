import { Info, List, Loader2, LocateFixed, X } from 'lucide-react';
import { useState } from 'react';

import { cn } from '@/shared/lib/cn';

export interface MapControlsProps {
  stationCount: number | null;
  isLocatingUser: boolean;
  isNearbySheetOpen: boolean;
  isRoutingMode?: boolean;
  onLocateMe: () => void;
  onToggleNearbySheet: () => void;
}

export function MapControls({
  stationCount,
  isLocatingUser,
  isNearbySheetOpen,
  isRoutingMode = false,
  onLocateMe,
  onToggleNearbySheet,
}: MapControlsProps) {
  const [isLegendOpen, setIsLegendOpen] = useState(false);

  return (
    <div
      className={cn(
        'absolute right-3 lg:right-4 z-20 flex flex-col items-end gap-2.5 pointer-events-none',
        isRoutingMode ? 'bottom-6' : 'bottom-20 lg:bottom-6',
        'pb-[env(safe-area-inset-bottom)] lg:pb-0',
      )}
    >
      {isLegendOpen && (
        <div
          role="region"
          aria-label="Chú thích màu trạm sạc"
          className="pointer-events-auto w-56 rounded-2xl border border-border/80 bg-surface/95 p-3.5 shadow-xl backdrop-blur-md"
        >
          <div className="mb-2.5 flex items-center justify-between gap-2">
            <h3 className="flex items-center gap-1.5 text-xs font-semibold text-ink-primary">
              <Info className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
              <span>Chú thích bản đồ</span>
            </h3>
            <button
              type="button"
              onClick={() => setIsLegendOpen(false)}
              aria-label="Đóng chú thích"
              className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          </div>

          <ul className="space-y-2 text-xs text-ink-secondary">
            <li className="flex items-center gap-2.5">
              <span className="h-3 w-3 shrink-0 rounded-full bg-brand ring-2 ring-surface shadow-xs" />
              <span>Trạm sạc ô tô điện</span>
            </li>
            <li className="flex items-center gap-2.5">
              <span className="h-3 w-3 shrink-0 rounded-full bg-route ring-2 ring-surface shadow-xs" />
              <span>Trạm sạc xe máy điện</span>
            </li>
            <li className="flex items-center gap-2.5">
              <span className="h-3 w-3 shrink-0 rounded-full bg-status-warn ring-2 ring-surface shadow-xs" />
              <span>Trạm đổi pin / Bảo trì</span>
            </li>
            <li className="flex items-center gap-2.5">
              <span className="h-3 w-3 shrink-0 rounded-full bg-status-danger ring-2 ring-surface shadow-xs" />
              <span>Ngừng hoạt động</span>
            </li>
            <li className="flex items-center gap-2.5 border-t border-border pt-2">
              <span className="flex h-4 w-4 shrink-0 items-center justify-center rounded-full border-2 border-user-location bg-surface shadow-xs">
                <span className="h-1.5 w-1.5 rounded-full bg-user-location" />
              </span>
              <span>Vị trí GPS của bạn</span>
            </li>
          </ul>
        </div>
      )}

      <div className="pointer-events-auto flex flex-col items-end gap-2">
        {!isRoutingMode && (
          <button
            type="button"
            onClick={onToggleNearbySheet}
            aria-label={
              isNearbySheetOpen ? 'Đóng danh sách trạm quanh đây' : 'Mở danh sách trạm quanh đây'
            }
            aria-pressed={isNearbySheetOpen}
            className={cn(
              'inline-flex min-h-11 items-center gap-2 rounded-2xl border px-3.5 text-xs font-semibold shadow-lg transition-colors cursor-pointer',
              'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/30',
              isNearbySheetOpen
                ? 'border-brand bg-brand text-white'
                : 'border-border/80 bg-surface text-ink-primary hover:bg-surface-subtle',
            )}
          >
            <List className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
            <span className="hidden sm:inline">Danh sách trạm</span>
            {stationCount !== null && (
              <span
                className={cn(
                  'rounded-full px-1.5 py-0.5 text-[11px] font-semibold tabular-nums',
                  isNearbySheetOpen ? 'bg-white/20 text-white' : 'bg-brand-soft text-brand',
                )}
              >
                {stationCount.toLocaleString('vi-VN')}
              </span>
            )}
          </button>
        )}

        <button
          type="button"
          onClick={() => setIsLegendOpen((prev) => !prev)}
          aria-label="Xem chú thích màu trạm sạc"
          aria-pressed={isLegendOpen}
          className={cn(
            'inline-flex h-11 w-11 items-center justify-center rounded-2xl border shadow-lg transition-colors cursor-pointer',
            'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/30',
            isLegendOpen
              ? 'border-brand bg-brand text-white'
              : 'border-border/80 bg-surface text-ink-primary hover:bg-surface-subtle',
          )}
        >
          <Info className="h-5 w-5" aria-hidden="true" />
        </button>

        <button
          type="button"
          onClick={onLocateMe}
          disabled={isLocatingUser}
          aria-label="Đưa bản đồ về vị trí của tôi"
          className={cn(
            'inline-flex h-11 w-11 items-center justify-center rounded-2xl border border-border/80 bg-surface text-user-location shadow-lg transition-colors cursor-pointer',
            'hover:bg-user-location-soft focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-user-location/30',
            'disabled:opacity-70',
          )}
        >
          {isLocatingUser ? (
            <Loader2 className="h-5 w-5 animate-spin" aria-hidden="true" />
          ) : (
            <LocateFixed className="h-5 w-5" aria-hidden="true" />
          )}
        </button>
      </div>
    </div>
  );
}

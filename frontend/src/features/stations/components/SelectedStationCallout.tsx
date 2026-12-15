import {
  BatteryCharging,
  Bike,
  Car,
  Clock,
  Navigation,
  Star,
  X,
  Zap,
} from 'lucide-react';
import { useState } from 'react';

import { getStationPinCategory } from '@/features/stations/components/stationPinStyle';
import type { StationPinCategory } from '@/features/stations/components/stationPinStyle';
import type { StationMapPin } from '@/features/stations/types/station.types';
import { Button } from '@/shared/components/ui';
import { OpeningStatus, StationStatus } from '@/shared/constants/evEnums';
import {
  OPENING_STATUS_LABELS,
  SERVICE_TYPE_LABELS,
  STATION_STATUS_LABELS,
} from '@/shared/constants/labels';
import { useToast } from '@/shared/hooks/toastContext';
import { cn } from '@/shared/lib/cn';
import { formatPowerKw } from '@/shared/lib/formatters';

export interface SelectedStationCalloutProps {
  pin: StationMapPin;
  onClose: () => void;
}

const CATEGORY_ICON_STYLES: Record<StationPinCategory, string> = {
  car: 'bg-brand-soft text-brand',
  motorbike: 'bg-route-soft text-route',
  swap: 'bg-status-warn-bg text-status-warn',
  default: 'bg-surface-subtle text-ink-secondary',
};

const STATUS_DOT_STYLES: Record<StationStatus, string> = {
  ACTIVE: 'bg-status-ok',
  MAINTENANCE: 'bg-status-warn',
  TEMPORARILY_CLOSED: 'bg-status-warn',
  INACTIVE: 'bg-status-danger',
  UNKNOWN: 'bg-status-unknown',
};

const OPENING_TEXT_STYLES: Record<OpeningStatus, string> = {
  OPEN: 'text-status-ok',
  CLOSED: 'text-status-danger',
  UNKNOWN: 'text-ink-muted',
};

function renderCategoryIcon(category: StationPinCategory) {
  switch (category) {
    case 'car':
      return <Car className="h-5 w-5" aria-hidden="true" />;
    case 'motorbike':
      return <Bike className="h-5 w-5" aria-hidden="true" />;
    case 'swap':
      return <BatteryCharging className="h-5 w-5" aria-hidden="true" />;
    case 'default':
      return <Zap className="h-5 w-5" aria-hidden="true" />;
  }
}

export function SelectedStationCallout({ pin, onClose }: SelectedStationCalloutProps) {
  const { pushToast } = useToast();
  const [favoriteState, setFavoriteState] = useState<{ stationId: string; saved: boolean }>({
    stationId: pin.id,
    saved: false,
  });

  const isFavorite = favoriteState.stationId === pin.id && favoriteState.saved;
  const category = getStationPinCategory(pin);
  const serviceSummary =
    pin.serviceTypes.length > 0
      ? pin.serviceTypes.map((type) => SERVICE_TYPE_LABELS[type]).join(' · ')
      : 'Trạm năng lượng EV';

  const handleToggleFavorite = () => {
    const nextSaved = !isFavorite;
    setFavoriteState({ stationId: pin.id, saved: nextSaved });
    pushToast({
      title: nextSaved ? 'Đã đánh dấu trạm yêu thích' : 'Đã bỏ đánh dấu yêu thích',
      description: 'Đồng bộ danh sách trạm yêu thích với tài khoản sẽ được kết nối tiếp theo.',
      tone: 'info',
    });
  };

  const handleQuickRoute = () => {
    pushToast({
      title: 'Sẵn sàng dẫn đường',
      description: `Tính năng chỉ đường nhanh từ vị trí của bạn đến "${pin.name}" đang được tích hợp.`,
      tone: 'info',
    });
  };

  return (
    <div
      role="region"
      aria-label={`Thông tin trạm ${pin.name}`}
      className={cn(
        'absolute left-3 right-3 bottom-20 lg:left-4 lg:right-auto lg:bottom-6 lg:w-[440px] z-30',
        'pb-[env(safe-area-inset-bottom)] lg:pb-0',
      )}
    >
      <div className="rounded-2xl border border-border/90 bg-surface/98 p-4 shadow-xl backdrop-blur-md space-y-3">
        <div className="flex items-start gap-3">
          <span
            className={cn(
              'flex h-10 w-10 shrink-0 items-center justify-center rounded-xl',
              CATEGORY_ICON_STYLES[category],
            )}
          >
            {renderCategoryIcon(category)}
          </span>

          <div className="min-w-0 flex-1">
            <h3 className="text-[15px] font-semibold text-ink-primary leading-snug line-clamp-2">
              {pin.name}
            </h3>
            <div className="mt-1 flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-xs text-ink-secondary">
              <span
                className={cn('h-2 w-2 shrink-0 rounded-full', STATUS_DOT_STYLES[pin.status])}
                aria-hidden="true"
              />
              <span className="font-medium text-ink-primary">
                {STATION_STATUS_LABELS[pin.status]}
              </span>
              <span className="text-border-strong" aria-hidden="true">
                •
              </span>
              <span className="truncate">{serviceSummary}</span>
            </div>
          </div>

          <div className="flex items-center gap-1 shrink-0 -mr-1 -mt-1">
            <button
              type="button"
              onClick={handleToggleFavorite}
              aria-label={isFavorite ? 'Bỏ khỏi trạm yêu thích' : 'Lưu vào trạm yêu thích'}
              aria-pressed={isFavorite}
              className={cn(
                'inline-flex h-9 w-9 items-center justify-center rounded-xl transition-colors cursor-pointer',
                isFavorite
                  ? 'bg-status-warn-bg text-status-warn'
                  : 'text-ink-muted hover:bg-surface-subtle hover:text-status-warn',
              )}
            >
              <Star
                className={cn('h-4.5 w-4.5', isFavorite && 'fill-current')}
                aria-hidden="true"
              />
            </button>

            <button
              type="button"
              onClick={onClose}
              aria-label="Đóng thẻ thông tin trạm"
              className="inline-flex h-9 w-9 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <X className="h-4.5 w-4.5" aria-hidden="true" />
            </button>
          </div>
        </div>

        <div className="grid grid-cols-2 divide-x divide-border rounded-xl border border-border/80 bg-canvas px-3 py-2.5">
          <div className="pr-3 min-w-0">
            <p className="text-[11px] font-medium text-ink-muted">Giờ mở cửa</p>
            <p
              className={cn(
                'mt-0.5 flex items-center gap-1.5 text-xs font-semibold truncate',
                OPENING_TEXT_STYLES[pin.openingStatus],
              )}
            >
              <Clock className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span className="truncate">{OPENING_STATUS_LABELS[pin.openingStatus]}</span>
            </p>
          </div>

          <div className="pl-3 min-w-0">
            <p className="text-[11px] font-medium text-ink-muted">Công suất tối đa</p>
            <p
              className={cn(
                'mt-0.5 flex items-center gap-1.5 text-xs font-semibold tabular-nums truncate',
                pin.maximumPowerKw !== null ? 'text-ink-primary' : 'text-ink-muted font-medium',
              )}
            >
              <Zap
                className={cn(
                  'h-3.5 w-3.5 shrink-0',
                  pin.maximumPowerKw !== null ? 'text-brand' : 'text-ink-muted',
                )}
                aria-hidden="true"
              />
              <span className="truncate">{formatPowerKw(pin.maximumPowerKw)}</span>
            </p>
          </div>
        </div>

        <Button
          variant="route"
          size="md"
          fullWidth
          leftIcon={<Navigation className="h-4 w-4" />}
          onClick={handleQuickRoute}
        >
          Chỉ đường tới trạm
        </Button>
      </div>
    </div>
  );
}

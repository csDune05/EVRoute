import { BatteryCharging, Bike, Car, Zap } from 'lucide-react';
import { useState } from 'react';

import type { StationPinCategory } from '@/features/stations/components/stationPinStyle';
import { cn } from '@/shared/lib/cn';
import { resolveMediaUrl } from '@/shared/lib/mediaUrl';

export interface StationPhotoProps {
  imageUrl: string | null | undefined;
  stationName: string;
  category: StationPinCategory;
  operatorLabel?: string | null;
  compact?: boolean;
  className?: string;
}

const FALLBACK_BG_STYLES: Record<StationPinCategory, string> = {
  car: 'bg-brand-soft/80 text-brand',
  motorbike: 'bg-route-soft/80 text-route',
  swap: 'bg-status-warn-bg/85 text-status-warn',
  default: 'bg-surface-subtle text-ink-secondary',
};

function renderFallbackIcon(category: StationPinCategory, compact: boolean) {
  const iconClass = compact ? 'h-6 w-6' : 'h-7 w-7';

  switch (category) {
    case 'car':
      return <Car className={iconClass} aria-hidden="true" />;
    case 'motorbike':
      return <Bike className={iconClass} aria-hidden="true" />;
    case 'swap':
      return <BatteryCharging className={iconClass} aria-hidden="true" />;
    case 'default':
      return <Zap className={iconClass} aria-hidden="true" />;
  }
}

export function StationPhoto({
  imageUrl,
  stationName,
  category,
  operatorLabel,
  compact = false,
  className,
}: StationPhotoProps) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null);
  const resolvedUrl = resolveMediaUrl(imageUrl);
  const canShowImage = Boolean(resolvedUrl && failedUrl !== resolvedUrl);

  if (canShowImage && resolvedUrl) {
    return (
      <div className={cn('relative overflow-hidden bg-surface-subtle', className)}>
        <img
          src={resolvedUrl}
          alt={`Ảnh trạm sạc ${stationName}`}
          loading="lazy"
          onError={() => setFailedUrl(resolvedUrl)}
          className="h-full w-full object-cover"
        />
      </div>
    );
  }

  if (compact) {
    return (
      <div
        className={cn(
          'relative flex items-center justify-center overflow-hidden border border-border/60',
          FALLBACK_BG_STYLES[category],
          className,
        )}
      >
        <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-surface/90 shadow-xs border border-border/50">
          {renderFallbackIcon(category, true)}
        </span>
      </div>
    );
  }

  return (
    <div
      className={cn(
        'relative flex w-full items-center justify-center overflow-hidden border-b border-border/60',
        FALLBACK_BG_STYLES[category],
        className,
      )}
    >
      <div className="flex flex-col items-center justify-center gap-1.5 px-4 text-center">
        <span className="flex h-12 w-12 items-center justify-center rounded-2xl bg-surface/90 shadow-xs border border-border/50">
          {renderFallbackIcon(category, false)}
        </span>
        <div className="space-y-0.5">
          {operatorLabel && <p className="ev-title-card">{operatorLabel}</p>}
          <p className="ev-caption ev-empty-value">Chưa có ảnh thực tế của trạm</p>
        </div>
      </div>
    </div>
  );
}

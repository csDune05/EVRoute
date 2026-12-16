import { BatteryCharging, Bike, Car, Maximize2, X, Zap } from 'lucide-react';
import { useEffect, useState } from 'react';
import { createPortal } from 'react-dom';

import type { StationPinCategory } from '@/features/stations/components/stationPinStyle';
import { cn } from '@/shared/lib/cn';
import { resolveMediaUrl } from '@/shared/lib/mediaUrl';

export interface StationPhotoProps {
  imageUrl: string | null | undefined;
  stationName: string;
  category: StationPinCategory;
  operatorLabel?: string | null;
  compact?: boolean;
  previewable?: boolean;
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
  previewable = false,
  className,
}: StationPhotoProps) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null);
  const [isLightboxOpen, setIsLightboxOpen] = useState(false);

  const resolvedUrl = resolveMediaUrl(imageUrl);
  const canShowImage = Boolean(resolvedUrl && failedUrl !== resolvedUrl);

  useEffect(() => {
    if (!isLightboxOpen) {
      return;
    }

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsLightboxOpen(false);
      }
    };

    window.addEventListener('keydown', handleKeyDown);

    return () => {
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isLightboxOpen]);

  if (canShowImage && resolvedUrl) {
    const lightbox =
      previewable && isLightboxOpen && typeof document !== 'undefined'
        ? createPortal(
            <div
              role="dialog"
              aria-modal="true"
              aria-label={`Xem ảnh phóng to của trạm ${stationName}`}
              onClick={() => setIsLightboxOpen(false)}
              className="fixed inset-0 z-[1200] flex flex-col items-center justify-center bg-ink-primary/85 p-4 backdrop-blur-sm"
            >
              <div
                onClick={(event) => event.stopPropagation()}
                className="relative flex max-w-[94vw] flex-col items-center gap-3"
              >
                <button
                  type="button"
                  onClick={() => setIsLightboxOpen(false)}
                  aria-label="Đóng xem ảnh phóng to"
                  className="absolute -top-11 right-0 inline-flex h-9 w-9 items-center justify-center rounded-full bg-surface/95 text-ink-primary shadow-lg hover:bg-surface cursor-pointer"
                >
                  <X className="h-5 w-5" aria-hidden="true" />
                </button>

                <img
                  src={resolvedUrl}
                  alt={`Ảnh trạm sạc ${stationName}`}
                  className="max-h-[82dvh] max-w-[94vw] rounded-2xl object-contain shadow-2xl bg-surface/10"
                />

                <p className="max-w-lg text-center text-xs font-medium text-white/90">
                  {stationName}
                </p>
              </div>
            </div>,
            document.body,
          )
        : null;

    if (previewable) {
      return (
        <>
          <button
            type="button"
            onClick={() => setIsLightboxOpen(true)}
            aria-label={`Xem ảnh phóng to của trạm ${stationName}`}
            className={cn(
              'group relative block overflow-hidden bg-surface-subtle text-left cursor-zoom-in focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/40',
              className,
            )}
          >
            <img
              src={resolvedUrl}
              alt={`Ảnh trạm sạc ${stationName}`}
              loading="lazy"
              onError={() => setFailedUrl(resolvedUrl)}
              className="h-full w-full object-cover transition-transform duration-200 group-hover:scale-[1.03]"
            />
            <span
              className={cn(
                'pointer-events-none absolute flex items-center justify-center rounded-lg bg-ink-primary/60 text-white backdrop-blur-[2px] transition-opacity',
                compact
                  ? 'bottom-1 right-1 h-5 w-5 opacity-85 group-hover:opacity-100'
                  : 'bottom-2.5 right-2.5 gap-1 px-2 py-1 text-[11px] font-medium opacity-85 group-hover:opacity-100',
              )}
            >
              <Maximize2 className={compact ? 'h-3 w-3' : 'h-3.5 w-3.5'} aria-hidden="true" />
              {!compact && <span>Phóng to</span>}
            </span>
          </button>
          {lightbox}
        </>
      );
    }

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

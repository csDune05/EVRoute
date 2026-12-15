import { AlertCircle, CheckCircle2, HelpCircle, XCircle } from 'lucide-react';

import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeSize, BadgeTone } from '@/shared/components/ui/Badge';
import type { AvailabilityFreshness, AvailabilityState } from '@/shared/constants/evEnums';
import { AVAILABILITY_STATE_LABELS } from '@/shared/constants/labels';

export interface AvailabilityBadgeProps {
  state: AvailabilityState | null | undefined;
  freshness?: AvailabilityFreshness | null;
  availableCount?: number | null;
  totalCount?: number | null;
  size?: BadgeSize;
  className?: string;
}

const STATE_TONE_MAP: Record<AvailabilityState, BadgeTone> = {
  AVAILABLE: 'ok',
  FULL: 'warn',
  UNAVAILABLE: 'danger',
  UNKNOWN: 'unknown',
};

function renderStateIcon(state: AvailabilityState) {
  switch (state) {
    case 'AVAILABLE':
      return <CheckCircle2 className="h-3.5 w-3.5" aria-hidden="true" />;
    case 'FULL':
      return <AlertCircle className="h-3.5 w-3.5" aria-hidden="true" />;
    case 'UNAVAILABLE':
      return <XCircle className="h-3.5 w-3.5" aria-hidden="true" />;
    case 'UNKNOWN':
      return <HelpCircle className="h-3.5 w-3.5" aria-hidden="true" />;
  }
}

export function AvailabilityBadge({
  state,
  freshness,
  availableCount,
  totalCount,
  size = 'md',
  className,
}: AvailabilityBadgeProps) {
  const safeState: AvailabilityState = state ?? 'UNKNOWN';
  const hasCounts =
    availableCount !== null &&
    availableCount !== undefined &&
    totalCount !== null &&
    totalCount !== undefined;

  let label = AVAILABILITY_STATE_LABELS[safeState];
  if (safeState === 'AVAILABLE' && hasCounts) {
    label = `Còn ${availableCount}/${totalCount} chỗ`;
  } else if (safeState === 'AVAILABLE' && availableCount !== null && availableCount !== undefined) {
    label = `Còn ${availableCount} chỗ`;
  } else if (safeState === 'FULL' && totalCount !== null && totalCount !== undefined) {
    label = `Hết chỗ (0/${totalCount})`;
  }

  if (freshness === 'STALE' && safeState !== 'UNKNOWN') {
    label = `${label} · Dữ liệu cũ`;
  }

  const tone: BadgeTone =
    freshness === 'STALE' && safeState === 'AVAILABLE' ? 'warn' : STATE_TONE_MAP[safeState];

  return (
    <Badge tone={tone} size={size} icon={renderStateIcon(safeState)} className={className}>
      {label}
    </Badge>
  );
}

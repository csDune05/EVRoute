import { Clock } from 'lucide-react';

import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeSize, BadgeTone } from '@/shared/components/ui/Badge';
import type { OpeningStatus } from '@/shared/constants/evEnums';
import { OPENING_STATUS_LABELS } from '@/shared/constants/labels';

export interface OpeningStatusBadgeProps {
  status: OpeningStatus | null | undefined;
  size?: BadgeSize;
  className?: string;
}

const OPENING_TONE_MAP: Record<OpeningStatus, BadgeTone> = {
  OPEN: 'ok',
  CLOSED: 'danger',
  UNKNOWN: 'unknown',
};

export function OpeningStatusBadge({
  status,
  size = 'sm',
  className,
}: OpeningStatusBadgeProps) {
  const safeStatus: OpeningStatus = status ?? 'UNKNOWN';

  return (
    <Badge
      tone={OPENING_TONE_MAP[safeStatus]}
      size={size}
      icon={<Clock className="h-3 w-3" aria-hidden="true" />}
      className={className}
    >
      {OPENING_STATUS_LABELS[safeStatus]}
    </Badge>
  );
}

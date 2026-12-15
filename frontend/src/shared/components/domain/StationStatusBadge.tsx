import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeSize, BadgeTone } from '@/shared/components/ui/Badge';
import type { StationStatus } from '@/shared/constants/evEnums';
import { STATION_STATUS_LABELS } from '@/shared/constants/labels';

export interface StationStatusBadgeProps {
  status: StationStatus;
  size?: BadgeSize;
  className?: string;
}

const STATUS_TONE_MAP: Record<StationStatus, BadgeTone> = {
  ACTIVE: 'ok',
  MAINTENANCE: 'warn',
  TEMPORARILY_CLOSED: 'warn',
  INACTIVE: 'danger',
  UNKNOWN: 'unknown',
};

export function StationStatusBadge({
  status,
  size = 'sm',
  className,
}: StationStatusBadgeProps) {
  return (
    <Badge tone={STATUS_TONE_MAP[status]} size={size} dot className={className}>
      {STATION_STATUS_LABELS[status]}
    </Badge>
  );
}

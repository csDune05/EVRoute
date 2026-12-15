import { Zap } from 'lucide-react';

import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeSize, BadgeTone } from '@/shared/components/ui/Badge';
import type { ChargingCurrentType } from '@/shared/constants/evEnums';
import { formatPowerKw } from '@/shared/lib/formatters';

export interface PowerBadgeProps {
  powerKw: number | null | undefined;
  currentType?: ChargingCurrentType | null;
  size?: BadgeSize;
  className?: string;
}

export function PowerBadge({
  powerKw,
  currentType,
  size = 'sm',
  className,
}: PowerBadgeProps) {
  const hasPower = powerKw !== null && powerKw !== undefined && Number.isFinite(powerKw);
  const formatted = formatPowerKw(powerKw);

  let tone: BadgeTone = 'unknown';
  if (hasPower) {
    if (currentType === 'DC' || powerKw >= 30) {
      tone = 'route';
    } else {
      tone = 'brand';
    }
  }

  const prefix = currentType && currentType !== 'UNKNOWN' ? `${currentType} · ` : '';

  return (
    <Badge
      tone={tone}
      size={size}
      icon={<Zap className="h-3 w-3" aria-hidden="true" />}
      className={className}
    >
      <span className={hasPower ? 'tabular-nums font-semibold' : 'ev-empty-value'}>
        {hasPower ? `${prefix}${formatted}` : formatted}
      </span>
    </Badge>
  );
}

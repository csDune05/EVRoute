import { Battery, BatteryCharging, BatteryLow, BatteryWarning } from 'lucide-react';

import { cn } from '@/shared/lib/cn';
import { formatSocPercent } from '@/shared/lib/formatters';

export interface SocProgressBarProps {
  socPercent: number | null | undefined;
  label?: string;
  targetSocPercent?: number | null;
  showIcon?: boolean;
  className?: string;
}

function getSocBarTone(soc: number): { bar: string; text: string } {
  if (soc < 15) {
    return { bar: 'bg-status-danger', text: 'text-status-danger' };
  }

  if (soc < 30) {
    return { bar: 'bg-status-warn', text: 'text-status-warn' };
  }

  return { bar: 'bg-status-ok', text: 'text-status-ok' };
}

function renderBatteryIcon(soc: number | null | undefined, isChargingTarget: boolean) {
  if (isChargingTarget) {
    return <BatteryCharging className="h-4 w-4 text-status-ok" aria-hidden="true" />;
  }

  if (soc === null || soc === undefined || !Number.isFinite(soc)) {
    return <Battery className="h-4 w-4 text-ink-muted" aria-hidden="true" />;
  }

  if (soc < 15) {
    return <BatteryWarning className="h-4 w-4 text-status-danger" aria-hidden="true" />;
  }

  if (soc < 30) {
    return <BatteryLow className="h-4 w-4 text-status-warn" aria-hidden="true" />;
  }

  return <Battery className="h-4 w-4 text-status-ok" aria-hidden="true" />;
}

export function SocProgressBar({
  socPercent,
  label,
  targetSocPercent,
  showIcon = true,
  className,
}: SocProgressBarProps) {
  const hasValue = socPercent !== null && socPercent !== undefined && Number.isFinite(socPercent);
  const clampedSoc = hasValue ? Math.min(100, Math.max(0, socPercent)) : 0;
  const tone = hasValue
    ? getSocBarTone(clampedSoc)
    : { bar: 'bg-border-strong', text: 'text-ink-muted' };

  const hasTarget =
    targetSocPercent !== null &&
    targetSocPercent !== undefined &&
    Number.isFinite(targetSocPercent);
  const clampedTarget = hasTarget ? Math.min(100, Math.max(0, targetSocPercent)) : null;

  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <div className="flex items-center justify-between gap-2 text-xs">
        <span className="inline-flex items-center gap-1.5 text-ink-secondary font-medium">
          {showIcon && renderBatteryIcon(socPercent, hasTarget)}
          <span>{label ?? 'Mức pin (SoC)'}</span>
        </span>

        <span className={cn('font-mono font-semibold tabular-nums', tone.text)}>
          {formatSocPercent(socPercent)}
          {hasTarget && (
            <span className="text-ink-muted font-normal">
              {' '}
              → <strong className="text-status-ok">{formatSocPercent(targetSocPercent)}</strong>
            </span>
          )}
        </span>
      </div>

      <div
        role="progressbar"
        aria-valuenow={hasValue ? Math.round(clampedSoc) : undefined}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-label={label ?? 'Mức pin hiện tại'}
        className="relative h-2.5 w-full overflow-hidden rounded-full bg-surface-subtle border border-border/60"
      >
        {clampedTarget !== null && (
          <div
            style={{ width: `${clampedTarget}%` }}
            className="absolute inset-y-0 left-0 rounded-full bg-brand/25 transition-all duration-300"
          />
        )}

        <div
          style={{ width: `${clampedSoc}%` }}
          className={cn(
            'relative h-full rounded-full transition-all duration-300',
            tone.bar,
          )}
        />
      </div>
    </div>
  );
}

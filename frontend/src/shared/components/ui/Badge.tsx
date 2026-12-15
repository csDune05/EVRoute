import type { HTMLAttributes, ReactNode } from 'react';

import { cn } from '@/shared/lib/cn';

export type BadgeTone = 'ok' | 'warn' | 'danger' | 'unknown' | 'brand' | 'route';
export type BadgeSize = 'sm' | 'md';

export interface BadgeProps extends HTMLAttributes<HTMLSpanElement> {
  tone?: BadgeTone;
  size?: BadgeSize;
  icon?: ReactNode;
  dot?: boolean;
}

const TONE_CLASSES: Record<BadgeTone, string> = {
  ok: 'bg-status-ok-bg text-status-ok border-status-ok/20',
  warn: 'bg-status-warn-bg text-status-warn border-status-warn/20',
  danger: 'bg-status-danger-bg text-status-danger border-status-danger/20',
  unknown: 'bg-status-unknown-bg text-status-unknown border-border',
  brand: 'bg-brand-soft text-brand border-brand/20',
  route: 'bg-route-soft text-route border-route/20',
};

const DOT_CLASSES: Record<BadgeTone, string> = {
  ok: 'bg-status-ok',
  warn: 'bg-status-warn',
  danger: 'bg-status-danger',
  unknown: 'bg-status-unknown',
  brand: 'bg-brand',
  route: 'bg-route',
};

const SIZE_CLASSES: Record<BadgeSize, string> = {
  sm: 'px-2 py-0.5 text-[11px] gap-1',
  md: 'px-2.5 py-1 text-xs gap-1.5',
};

export function Badge({
  tone = 'unknown',
  size = 'md',
  icon,
  dot = false,
  className,
  children,
  ...rest
}: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border font-medium leading-none whitespace-nowrap',
        TONE_CLASSES[tone],
        SIZE_CLASSES[size],
        className,
      )}
      {...rest}
    >
      {dot && (
        <span
          className={cn('h-1.5 w-1.5 rounded-full shrink-0', DOT_CLASSES[tone])}
          aria-hidden="true"
        />
      )}
      {icon && <span className="shrink-0 inline-flex items-center">{icon}</span>}
      <span className="inline-flex items-center gap-1">{children}</span>
    </span>
  );
}

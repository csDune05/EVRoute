import type { HTMLAttributes } from 'react';

import { cn } from '@/shared/lib/cn';

export interface SkeletonProps extends HTMLAttributes<HTMLDivElement> {
  variant?: 'text' | 'rect' | 'circle';
}

export function Skeleton({ variant = 'rect', className, ...rest }: SkeletonProps) {
  return (
    <div
      aria-hidden="true"
      className={cn(
        'animate-pulse bg-surface-subtle',
        variant === 'text' && 'h-4 rounded-md',
        variant === 'rect' && 'rounded-xl',
        variant === 'circle' && 'rounded-full',
        className,
      )}
      {...rest}
    />
  );
}

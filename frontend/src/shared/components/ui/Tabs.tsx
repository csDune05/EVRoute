import type { ReactNode } from 'react';

import { cn } from '@/shared/lib/cn';

export interface TabItem<T extends string = string> {
  value: T;
  label: string;
  icon?: ReactNode;
  badge?: string | number;
}

export interface TabsProps<T extends string = string> {
  items: TabItem<T>[];
  value: T;
  onChange: (value: T) => void;
  fullWidth?: boolean;
  className?: string;
}

export function Tabs<T extends string = string>({
  items,
  value,
  onChange,
  fullWidth = false,
  className,
}: TabsProps<T>) {
  return (
    <div
      role="tablist"
      className={cn(
        'inline-flex items-center gap-1 rounded-xl bg-surface-subtle p-1 border border-border',
        fullWidth && 'flex w-full',
        className,
      )}
    >
      {items.map((item) => {
        const isActive = item.value === value;

        return (
          <button
            key={item.value}
            type="button"
            role="tab"
            aria-selected={isActive}
            onClick={() => onChange(item.value)}
            className={cn(
              'inline-flex items-center justify-center gap-1.5 min-h-10 lg:min-h-9 px-2.5 rounded-lg text-xs font-semibold transition-all cursor-pointer whitespace-nowrap shrink-0',
              fullWidth && 'flex-1',
              isActive
                ? 'bg-surface text-ink-primary shadow-xs border border-border/60'
                : 'text-ink-secondary hover:text-ink-primary border border-transparent',
            )}
          >
            {item.icon && <span className="shrink-0 inline-flex items-center">{item.icon}</span>}
            <span>{item.label}</span>
            {item.badge !== undefined && (
              <span
                className={cn(
                  'rounded-full px-1.5 py-0.5 text-[10px] font-mono tabular-nums',
                  isActive ? 'bg-brand-soft text-brand' : 'bg-border text-ink-secondary',
                )}
              >
                {item.badge}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}

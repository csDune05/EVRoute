import type { ReactNode } from 'react';
import { Inbox } from 'lucide-react';

import { cn } from '@/shared/lib/cn';

export interface EmptyStateProps {
  title: string;
  description?: string;
  icon?: ReactNode;
  action?: ReactNode;
  className?: string;
}

export function EmptyState({
  title,
  description,
  icon,
  action,
  className,
}: EmptyStateProps) {
  return (
    <div
      className={cn(
        'flex flex-col items-center justify-center text-center py-10 px-4 rounded-2xl border border-dashed border-border-strong bg-surface',
        className,
      )}
    >
      <div className="mb-3 flex h-12 w-12 items-center justify-center rounded-2xl bg-surface-subtle text-ink-muted">
        {icon ?? <Inbox className="h-6 w-6" aria-hidden="true" />}
      </div>

      <h3 className="text-sm font-semibold text-ink-primary">{title}</h3>

      {description && <p className="mt-1 max-w-sm text-xs text-ink-secondary">{description}</p>}

      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}

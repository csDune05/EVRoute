import { useId } from 'react';
import type { InputHTMLAttributes, ReactNode } from 'react';

import { cn } from '@/shared/lib/cn';

export interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  hint?: string;
  error?: string;
  leftAddon?: ReactNode;
  rightAddon?: ReactNode;
  containerClassName?: string;
}

export function Input({
  id,
  label,
  hint,
  error,
  leftAddon,
  rightAddon,
  containerClassName,
  className,
  disabled,
  ...rest
}: InputProps) {
  const generatedId = useId();
  const inputId = id ?? generatedId;

  return (
    <div className={cn('flex flex-col gap-1.5', containerClassName)}>
      {label && (
        <label htmlFor={inputId} className="text-xs font-medium text-ink-secondary">
          {label}
        </label>
      )}

      <div
        className={cn(
          'flex items-center min-h-11 lg:min-h-10 rounded-xl border bg-surface px-3 gap-2 transition-colors',
          'focus-within:ring-2 focus-within:ring-brand/25 focus-within:border-brand',
          error ? 'border-status-danger focus-within:ring-status-danger/25 focus-within:border-status-danger' : 'border-border-strong',
          disabled && 'bg-surface-subtle opacity-60 cursor-not-allowed',
        )}
      >
        {leftAddon && <span className="shrink-0 text-ink-muted inline-flex items-center">{leftAddon}</span>}

        <input
          id={inputId}
          disabled={disabled}
          aria-invalid={Boolean(error)}
          className={cn(
            'w-full bg-transparent text-ink-primary placeholder:text-ink-muted focus:outline-none',
            'text-base lg:text-sm',
            className,
          )}
          {...rest}
        />

        {rightAddon && (
          <span className="shrink-0 text-ink-muted inline-flex items-center">{rightAddon}</span>
        )}
      </div>

      {error ? (
        <p role="alert" className="text-xs text-status-danger">
          {error}
        </p>
      ) : (
        hint && <p className="text-xs text-ink-muted">{hint}</p>
      )}
    </div>
  );
}

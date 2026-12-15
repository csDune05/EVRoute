import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Loader2 } from 'lucide-react';

import { cn } from '@/shared/lib/cn';

export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'route';
export type ButtonSize = 'sm' | 'md' | 'lg';

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  size?: ButtonSize;
  isLoading?: boolean;
  leftIcon?: ReactNode;
  rightIcon?: ReactNode;
  fullWidth?: boolean;
}

const VARIANT_CLASSES: Record<ButtonVariant, string> = {
  primary:
    'bg-brand text-white hover:bg-brand-hover focus-visible:ring-brand/30 border-transparent shadow-xs',
  route:
    'bg-route text-white hover:bg-route-hover focus-visible:ring-route/30 border-transparent shadow-xs',
  secondary:
    'bg-surface text-ink-primary hover:bg-surface-subtle focus-visible:ring-brand/25 border-border-strong',
  ghost:
    'bg-transparent text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary focus-visible:ring-brand/25 border-transparent',
  danger:
    'bg-status-danger text-white hover:opacity-90 focus-visible:ring-status-danger/30 border-transparent shadow-xs',
};

const SIZE_CLASSES: Record<ButtonSize, string> = {
  sm: 'min-h-10 lg:min-h-9 px-3 text-xs font-medium gap-1.5 rounded-lg',
  md: 'min-h-11 lg:min-h-10 px-4 text-[13px] lg:text-sm font-semibold gap-2 rounded-xl',
  lg: 'min-h-11 lg:min-h-11 px-5 text-[13.5px] lg:text-sm font-semibold gap-2 rounded-xl',
};

export function Button({
  variant = 'primary',
  size = 'md',
  isLoading = false,
  leftIcon,
  rightIcon,
  fullWidth = false,
  disabled,
  type = 'button',
  className,
  children,
  ...rest
}: ButtonProps) {
  const isDisabled = disabled || isLoading;

  return (
    <button
      type={type}
      disabled={isDisabled}
      className={cn(
        'inline-flex items-center justify-center border font-medium transition-colors duration-150 select-none cursor-pointer',
        'focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-1',
        'disabled:opacity-50 disabled:cursor-not-allowed',
        VARIANT_CLASSES[variant],
        SIZE_CLASSES[size],
        fullWidth && 'w-full',
        className,
      )}
      {...rest}
    >
      {isLoading ? (
        <Loader2 className="h-4 w-4 animate-spin shrink-0" aria-hidden="true" />
      ) : (
        leftIcon && <span className="shrink-0 inline-flex items-center">{leftIcon}</span>
      )}
      <span>{children}</span>
      {!isLoading && rightIcon && (
        <span className="shrink-0 inline-flex items-center">{rightIcon}</span>
      )}
    </button>
  );
}

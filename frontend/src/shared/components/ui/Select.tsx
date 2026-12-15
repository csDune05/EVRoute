import { Check, ChevronDown } from 'lucide-react';
import { useEffect, useId, useRef, useState } from 'react';
import type { KeyboardEvent } from 'react';

import { cn } from '@/shared/lib/cn';

export interface SelectOption {
  value: string;
  label: string;
  description?: string;
  disabled?: boolean;
}

export interface SelectProps {
  id?: string;
  label?: string;
  hint?: string;
  error?: string;
  options: readonly SelectOption[];
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  disabled?: boolean;
  size?: 'sm' | 'md';
  containerClassName?: string;
  className?: string;
  ariaLabel?: string;
}

export function Select({
  id,
  label,
  hint,
  error,
  options,
  value,
  onValueChange,
  placeholder = 'Chọn một tùy chọn...',
  disabled = false,
  size = 'md',
  containerClassName,
  className,
  ariaLabel,
}: SelectProps) {
  const generatedId = useId();
  const triggerId = id ?? generatedId;
  const listboxId = `${triggerId}-listbox`;

  const containerRef = useRef<HTMLDivElement | null>(null);
  const [isOpen, setIsOpen] = useState(false);

  const selectedOption = options.find((option) => option.value === value) ?? null;

  useEffect(() => {
    if (!isOpen) {
      return;
    }

    const handlePointerDown = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (event: globalThis.KeyboardEvent) => {
      if (event.key === 'Escape') {
        setIsOpen(false);
      }
    };

    document.addEventListener('mousedown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);

    return () => {
      document.removeEventListener('mousedown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const handleSelectOption = (option: SelectOption) => {
    if (option.disabled) {
      return;
    }

    onValueChange(option.value);
    setIsOpen(false);
  };

  const handleTriggerKeyDown = (event: KeyboardEvent<HTMLButtonElement>) => {
    if (disabled) {
      return;
    }

    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      const enabledOptions = options.filter((option) => !option.disabled);
      if (enabledOptions.length === 0) {
        return;
      }

      if (!isOpen) {
        setIsOpen(true);

        return;
      }

      const currentIndex = enabledOptions.findIndex((option) => option.value === value);
      const delta = event.key === 'ArrowDown' ? 1 : -1;
      const nextIndex =
        currentIndex === -1
          ? 0
          : (currentIndex + delta + enabledOptions.length) % enabledOptions.length;
      const nextOption = enabledOptions[nextIndex];
      if (nextOption) {
        onValueChange(nextOption.value);
      }
    }
  };

  return (
    <div ref={containerRef} className={cn('flex flex-col gap-1.5', containerClassName)}>
      {label && (
        <label htmlFor={triggerId} className="ev-label">
          {label}
        </label>
      )}

      <div className="relative">
        <button
          id={triggerId}
          type="button"
          disabled={disabled}
          aria-label={ariaLabel}
          aria-haspopup="listbox"
          aria-expanded={isOpen}
          aria-controls={listboxId}
          aria-invalid={Boolean(error)}
          onClick={() => setIsOpen((prev) => !prev)}
          onKeyDown={handleTriggerKeyDown}
          className={cn(
            'flex w-full items-center justify-between gap-2 rounded-xl border bg-surface px-3 text-left transition-all',
            'text-[13.5px] lg:text-sm font-medium',
            size === 'sm' ? 'h-9' : 'min-h-10 lg:min-h-9 py-2',
            'focus:outline-none focus:ring-2 focus:ring-brand/20 focus:border-brand',
            error
              ? 'border-status-danger focus:ring-status-danger/20 focus:border-status-danger'
              : isOpen
                ? 'border-brand ring-2 ring-brand/20'
                : 'border-border hover:border-border-strong',
            disabled ? 'bg-surface-subtle opacity-60 cursor-not-allowed' : 'cursor-pointer',
            className,
          )}
        >
          <span
            className={cn(
              'truncate',
              selectedOption ? 'text-ink-primary' : 'text-ink-muted font-normal',
            )}
          >
            {selectedOption ? selectedOption.label : placeholder}
          </span>

          <ChevronDown
            className={cn(
              'h-4 w-4 shrink-0 text-ink-muted transition-transform duration-150',
              isOpen && 'rotate-180 text-brand',
            )}
            aria-hidden="true"
          />
        </button>

        {isOpen && (
          <ul
            id={listboxId}
            role="listbox"
            aria-label={label ?? ariaLabel ?? 'Danh sách tùy chọn'}
            className="absolute left-0 right-0 top-full z-50 mt-1.5 max-h-60 overflow-y-auto rounded-xl border border-border bg-surface p-1 shadow-xl ring-1 ring-ink-primary/5"
          >
            {options.map((option) => {
              const isSelected = option.value === value;

              return (
                <li key={option.value || '__empty__'} role="presentation">
                  <button
                    type="button"
                    role="option"
                    aria-selected={isSelected}
                    disabled={option.disabled}
                    onClick={() => handleSelectOption(option)}
                    className={cn(
                      'flex w-full items-center justify-between gap-2 rounded-lg px-2.5 py-2 text-left text-[13px] transition-colors',
                      option.disabled
                        ? 'text-ink-muted opacity-50 cursor-not-allowed'
                        : isSelected
                          ? 'bg-brand-soft/75 text-brand font-semibold cursor-pointer'
                          : 'text-ink-primary hover:bg-surface-subtle cursor-pointer',
                    )}
                  >
                    <span className="min-w-0 flex-1">
                      <span className="block truncate">{option.label}</span>
                      {option.description && (
                        <span className="block truncate text-[11px] font-normal text-ink-muted">
                          {option.description}
                        </span>
                      )}
                    </span>

                    {isSelected && (
                      <Check className="h-3.5 w-3.5 shrink-0 text-brand" aria-hidden="true" />
                    )}
                  </button>
                </li>
              );
            })}
          </ul>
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

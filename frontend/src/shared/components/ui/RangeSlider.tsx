import { useId } from 'react';

import { cn } from '@/shared/lib/cn';

export interface RangeSliderProps {
  label: string;
  value: number;
  min: number;
  max: number;
  step?: number;
  valueLabel?: string;
  disabled?: boolean;
  onChange: (value: number) => void;
  className?: string;
}

export function RangeSlider({
  label,
  value,
  min,
  max,
  step = 1,
  valueLabel,
  disabled = false,
  onChange,
  className,
}: RangeSliderProps) {
  const id = useId();

  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <div className="flex items-center justify-between gap-2">
        <label htmlFor={id} className="text-xs font-medium text-ink-secondary">
          {label}
        </label>
        <span className="text-xs font-mono font-semibold tabular-nums text-ink-primary">
          {valueLabel ?? value}
        </span>
      </div>

      <input
        id={id}
        type="range"
        min={min}
        max={max}
        step={step}
        value={value}
        disabled={disabled}
        onChange={(event) => onChange(Number(event.target.value))}
        className={cn(
          'w-full h-2 rounded-lg appearance-none bg-surface-subtle accent-brand cursor-pointer',
          disabled && 'opacity-50 cursor-not-allowed',
        )}
      />
    </div>
  );
}

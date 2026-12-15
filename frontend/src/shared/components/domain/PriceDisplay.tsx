import type { ServicePriceType } from '@/shared/constants/evEnums';
import { cn } from '@/shared/lib/cn';
import { formatPrice } from '@/shared/lib/formatters';

export interface PriceDisplayProps {
  amount: number | null | undefined;
  priceType?: ServicePriceType | null;
  currency?: string | null;
  className?: string;
}

export function PriceDisplay({
  amount,
  priceType,
  currency,
  className,
}: PriceDisplayProps) {
  const isKnown = amount !== null && amount !== undefined && Number.isFinite(amount);

  return (
    <span
      className={cn(
        isKnown ? 'ev-metric' : 'ev-meta ev-empty-value',
        className,
      )}
    >
      {formatPrice(amount, priceType, currency)}
    </span>
  );
}

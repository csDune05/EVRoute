import { ChevronLeft, ChevronRight } from 'lucide-react';

import { Button } from '@/shared/components/ui/Button';
import { cn } from '@/shared/lib/cn';

export interface PaginationProps {
  page: number;
  totalPages: number;
  totalElements?: number;
  onPageChange: (nextPage: number) => void;
  className?: string;
}

export function Pagination({
  page,
  totalPages,
  totalElements,
  onPageChange,
  className,
}: PaginationProps) {
  if (totalPages <= 1) {
    return null;
  }

  const safeCurrent = Math.min(Math.max(1, page), totalPages);

  return (
    <nav
      aria-label="Phân trang"
      className={cn('flex items-center justify-between gap-2 py-2', className)}
    >
      <Button
        variant="secondary"
        size="sm"
        disabled={safeCurrent <= 1}
        onClick={() => onPageChange(safeCurrent - 1)}
        leftIcon={<ChevronLeft className="h-4 w-4" />}
      >
        Trước
      </Button>

      <div className="text-xs text-ink-secondary text-center">
        <span className="font-mono font-semibold text-ink-primary tabular-nums">
          {safeCurrent} / {totalPages}
        </span>
        {totalElements !== undefined && (
          <span className="hidden sm:inline text-ink-muted">
            {' '}
            ({totalElements.toLocaleString('vi-VN')} kết quả)
          </span>
        )}
      </div>

      <Button
        variant="secondary"
        size="sm"
        disabled={safeCurrent >= totalPages}
        onClick={() => onPageChange(safeCurrent + 1)}
        rightIcon={<ChevronRight className="h-4 w-4" />}
      >
        Sau
      </Button>
    </nav>
  );
}

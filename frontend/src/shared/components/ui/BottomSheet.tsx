import { useRef, useState } from 'react';
import type { ReactNode, TouchEvent } from 'react';
import { ChevronDown, ChevronUp } from 'lucide-react';

import { cn } from '@/shared/lib/cn';

export type BottomSheetStage = 'peek' | 'half' | 'full';

export interface BottomSheetProps {
  stage?: BottomSheetStage;
  defaultStage?: BottomSheetStage;
  onStageChange?: (stage: BottomSheetStage) => void;
  header?: ReactNode;
  children: ReactNode;
  className?: string;
}

const MOBILE_HEIGHT_CLASSES: Record<BottomSheetStage, string> = {
  peek: 'h-[144px]',
  half: 'h-[52dvh]',
  full: 'h-[calc(100dvh-5rem)]',
};

const STAGE_ORDER: BottomSheetStage[] = ['peek', 'half', 'full'];

export function BottomSheet({
  stage: controlledStage,
  defaultStage = 'peek',
  onStageChange,
  header,
  children,
  className,
}: BottomSheetProps) {
  const [internalStage, setInternalStage] = useState<BottomSheetStage>(defaultStage);
  const touchStartYRef = useRef<number | null>(null);

  const stage = controlledStage ?? internalStage;

  const updateStage = (nextStage: BottomSheetStage) => {
    if (controlledStage === undefined) {
      setInternalStage(nextStage);
    }

    onStageChange?.(nextStage);
  };

  const handleToggleStage = () => {
    const currentIndex = STAGE_ORDER.indexOf(stage);
    const nextStage = STAGE_ORDER[(currentIndex + 1) % STAGE_ORDER.length];
    updateStage(nextStage);
  };

  const handleStepUp = () => {
    if (stage === 'peek') {
      updateStage('half');
    } else if (stage === 'half') {
      updateStage('full');
    }
  };

  const handleStepDown = () => {
    if (stage === 'full') {
      updateStage('half');
    } else if (stage === 'half') {
      updateStage('peek');
    }
  };

  const handleTouchStart = (event: TouchEvent<HTMLDivElement>) => {
    touchStartYRef.current = event.touches[0]?.clientY ?? null;
  };

  const handleTouchEnd = (event: TouchEvent<HTMLDivElement>) => {
    if (touchStartYRef.current === null) {
      return;
    }

    const endY = event.changedTouches[0]?.clientY;
    if (endY === undefined) {
      return;
    }

    const deltaY = touchStartYRef.current - endY;
    touchStartYRef.current = null;

    if (deltaY > 36) {
      handleStepUp();
    } else if (deltaY < -36) {
      handleStepDown();
    }
  };

  return (
    <section
      aria-label="Bảng thông tin bản đồ"
      className={cn(
        'fixed inset-x-0 bottom-16 z-30 flex flex-col bg-surface border-t border-border rounded-t-2xl shadow-lg',
        'transition-[height] duration-200 ease-out',
        MOBILE_HEIGHT_CLASSES[stage],
        'lg:absolute lg:inset-x-auto lg:top-4 lg:left-4 lg:bottom-4 lg:w-[400px] lg:h-auto lg:rounded-2xl lg:border',
        className,
      )}
    >
      <div
        onTouchStart={handleTouchStart}
        onTouchEnd={handleTouchEnd}
        className="flex flex-col shrink-0 border-b border-border/80 select-none"
      >
        <div className="flex items-center justify-between px-3 pt-2 pb-1 lg:hidden">
          <button
            type="button"
            onClick={handleStepDown}
            disabled={stage === 'peek'}
            aria-label="Thu gọn bảng"
            className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle disabled:opacity-30 cursor-pointer"
          >
            <ChevronDown className="h-4 w-4" aria-hidden="true" />
          </button>

          <button
            type="button"
            onClick={handleToggleStage}
            aria-label="Thay đổi kích thước bảng"
            className="flex items-center justify-center py-2 px-6 cursor-pointer"
          >
            <span className="block h-1.5 w-10 rounded-full bg-border-strong" />
          </button>

          <button
            type="button"
            onClick={handleStepUp}
            disabled={stage === 'full'}
            aria-label="Mở rộng bảng"
            className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle disabled:opacity-30 cursor-pointer"
          >
            <ChevronUp className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>

        {header && <div className="px-4 pb-3 pt-1 lg:pt-3.5">{header}</div>}
      </div>

      <div className="flex-1 overflow-y-auto px-4 py-3">{children}</div>
    </section>
  );
}

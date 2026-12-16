import { Sparkles } from 'lucide-react';

import { cn } from '@/shared/lib/cn';

export interface AssistantFloatingTriggerProps {
  isOpen: boolean;
  isRoutingMode: boolean;
  hideOnMobile?: boolean;
  onClick: () => void;
}

export function AssistantFloatingTrigger({
  isOpen,
  isRoutingMode,
  hideOnMobile = false,
  onClick,
}: AssistantFloatingTriggerProps) {
  if (isOpen) {
    return null;
  }

  return (
    <button
      type="button"
      onClick={onClick}
      aria-label="Mở trợ lý EVRoute AI"
      className={cn(
        'fixed z-25 items-center gap-2 rounded-2xl border border-brand/25 bg-brand text-white shadow-lg transition-all cursor-pointer',
        hideOnMobile ? 'hidden lg:inline-flex' : 'inline-flex',
        'hover:bg-brand-hover active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/40',
        'h-11 px-3.5 text-xs font-semibold',
        isRoutingMode
          ? 'right-3 bottom-40 lg:bottom-auto lg:top-[76px] lg:right-4'
          : 'left-3 bottom-20 lg:left-auto lg:bottom-auto lg:top-[76px] lg:right-4',
      )}
    >
      <Sparkles className="h-4 w-4 shrink-0" aria-hidden="true" />
      <span>EVRoute AI</span>
    </button>
  );
}

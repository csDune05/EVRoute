import { ArrowLeft, MessageSquare, Plus, Trash2 } from 'lucide-react';
import { useState } from 'react';

import type { ConversationSummaryResponse } from '@/features/assistant/types/assistant.types';
import { Skeleton } from '@/shared/components/ui';
import { cn } from '@/shared/lib/cn';
import { formatDateTime } from '@/shared/lib/formatters';

export interface AssistantHistoryPanelProps {
  conversations: ConversationSummaryResponse[];
  activeConversationId: string | null;
  isLoading: boolean;
  onSelect: (conversationId: string) => void;
  onDelete: (conversationId: string) => Promise<void>;
  onStartNew: () => void;
  onBack: () => void;
}

export function AssistantHistoryPanel({
  conversations,
  activeConversationId,
  isLoading,
  onSelect,
  onDelete,
  onStartNew,
  onBack,
}: AssistantHistoryPanelProps) {
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const handleDelete = async (id: string) => {
    setDeletingId(id);
    try {
      await onDelete(id);
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="flex flex-1 flex-col min-h-0">
      <div className="flex items-center justify-between gap-2 border-b border-border px-3.5 py-2.5">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center gap-1.5 rounded-lg px-2 py-1 text-xs font-semibold text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Quay lại chat</span>
        </button>

        <button
          type="button"
          onClick={onStartNew}
          className="inline-flex items-center gap-1 rounded-lg bg-brand-soft px-2.5 py-1 text-xs font-semibold text-brand hover:bg-brand-soft/80 cursor-pointer"
        >
          <Plus className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Hội thoại mới</span>
        </button>
      </div>

      <div className="flex-1 overflow-y-auto p-3 space-y-2">
        {isLoading ? (
          <>
            <Skeleton className="h-14 w-full" />
            <Skeleton className="h-14 w-full" />
            <Skeleton className="h-14 w-full" />
          </>
        ) : conversations.length === 0 ? (
          <div className="flex flex-col items-center justify-center py-10 text-center text-ink-muted">
            <MessageSquare className="h-8 w-8 mb-2 opacity-40" aria-hidden="true" />
            <p className="text-xs font-medium text-ink-secondary">Chưa có lịch sử hội thoại</p>
            <p className="mt-1 text-[11px]">Các cuộc trò chuyện mới của bạn sẽ tự động được lưu lại.</p>
          </div>
        ) : (
          conversations.map((item) => {
            const isActive = item.id === activeConversationId;
            return (
              <div
                key={item.id}
                className={cn(
                  'group flex items-start gap-2 rounded-xl border p-2.5 transition-colors',
                  isActive
                    ? 'border-brand/40 bg-brand-soft/50'
                    : 'border-border bg-canvas hover:bg-surface-subtle',
                )}
              >
                <button
                  type="button"
                  onClick={() => onSelect(item.id)}
                  className="min-w-0 flex-1 text-left cursor-pointer"
                >
                  <p className="truncate text-xs font-semibold text-ink-primary">{item.title}</p>
                  {item.lastMessagePreview && (
                    <p className="mt-0.5 line-clamp-2 text-[11px] text-ink-muted">
                      {item.lastMessagePreview}
                    </p>
                  )}
                  <p className="mt-1 text-[10px] text-ink-muted">{formatDateTime(item.updatedAt)}</p>
                </button>

                <button
                  type="button"
                  disabled={deletingId === item.id}
                  onClick={() => void handleDelete(item.id)}
                  aria-label="Xóa hội thoại"
                  className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg text-ink-muted hover:bg-status-danger-bg hover:text-status-danger cursor-pointer disabled:opacity-40"
                >
                  <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                </button>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}

import { AlertCircle, CheckCircle2, MapPin, Navigation, Sparkles } from 'lucide-react';
import { useMemo } from 'react';

import type { MapActionResponse, UiChatMessage } from '@/features/assistant/types/assistant.types';
import { parseAssistantReplyBlocks } from '@/features/assistant/utils/assistantFormatting';
import { cn } from '@/shared/lib/cn';

export interface AssistantMessageBubbleProps {
  message: UiChatMessage;
  isLatestAssistant: boolean;
  disabled?: boolean;
  onReplayMapAction: (action: MapActionResponse) => void;
  onSelectFollowUp: (prompt: string) => void;
}

export function AssistantMessageBubble({
  message,
  isLatestAssistant,
  disabled = false,
  onReplayMapAction,
  onSelectFollowUp,
}: AssistantMessageBubbleProps) {
  const isUser = message.role === 'USER';
  const blocks = useMemo(
    () => (isUser ? [] : parseAssistantReplyBlocks(message.content)),
    [isUser, message.content],
  );

  if (isUser) {
    return (
      <div className="flex justify-end">
        <div className="max-w-[85%] rounded-2xl rounded-br-md bg-brand px-3.5 py-2.5 text-[13px] leading-relaxed text-white shadow-xs">
          {message.content}
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col items-start gap-2">
      <div className="flex items-center gap-1.5 px-0.5 text-[11px] font-semibold text-brand">
        <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
        <span>EVRoute AI</span>
      </div>

      {message.toolTraces.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {message.toolTraces.map((trace, index) => (
            <span
              key={`${trace.toolName}-${index}`}
              className={cn(
                'inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium',
                trace.succeeded
                  ? 'border-brand/20 bg-brand-soft/70 text-brand'
                  : 'border-status-warn/30 bg-status-warn-bg text-status-warn',
              )}
            >
              {trace.succeeded ? (
                <CheckCircle2 className="h-3 w-3 shrink-0" aria-hidden="true" />
              ) : (
                <AlertCircle className="h-3 w-3 shrink-0" aria-hidden="true" />
              )}
              <span className="truncate max-w-[260px]">{trace.summary}</span>
            </span>
          ))}
        </div>
      )}

      <div className="w-full rounded-2xl rounded-tl-md border border-border bg-canvas px-3.5 py-3 text-[13px] leading-relaxed text-ink-primary space-y-1.5">
        {blocks.map((block, blockIndex) => {
          const inlineContent = block.segments.map((seg, segIndex) =>
            seg.type === 'bold' ? (
              <strong key={segIndex} className="font-semibold text-ink-primary">
                {seg.content}
              </strong>
            ) : (
              <span key={segIndex}>{seg.content}</span>
            ),
          );

          if (block.type === 'bullet') {
            return (
              <div key={blockIndex} className="flex items-start gap-2">
                <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-brand" />
                <p className="min-w-0 flex-1 break-words">{inlineContent}</p>
              </div>
            );
          }

          return (
            <p key={blockIndex} className="break-words">
              {inlineContent}
            </p>
          );
        })}
      </div>

      {message.mapActions.length > 0 && (
        <div className="flex w-full flex-col gap-1.5">
          {message.mapActions.map((action, index) => {
            const isRoute =
              action.type === 'SHOW_POINT_TO_POINT_ROUTE' ||
              action.type === 'SHOW_BEST_STATIONS' ||
              action.type === 'SHOW_EV_TRIP_PLAN';

            return (
              <button
                key={`${action.type}-${index}`}
                type="button"
                onClick={() => onReplayMapAction(action)}
                className="flex w-full items-center justify-between gap-2 rounded-xl border border-brand/25 bg-brand-soft/60 px-3 py-2 text-left text-xs font-semibold text-brand hover:bg-brand-soft transition-colors cursor-pointer"
              >
                <span className="flex items-center gap-2 min-w-0">
                  {isRoute ? (
                    <Navigation className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                  ) : (
                    <MapPin className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                  )}
                  <span className="truncate">{action.label}</span>
                </span>
                <span className="shrink-0 text-[11px] font-medium opacity-80">Xem bản đồ</span>
              </button>
            );
          })}
        </div>
      )}

      {isLatestAssistant && message.suggestedFollowUps.length > 0 && (
        <div className="flex flex-wrap gap-1.5 pt-0.5">
          {message.suggestedFollowUps.map((prompt) => (
            <button
              key={prompt}
              type="button"
              disabled={disabled}
              onClick={() => onSelectFollowUp(prompt)}
              className="rounded-full border border-border bg-surface px-2.5 py-1 text-[11px] font-medium text-ink-secondary hover:border-brand/40 hover:bg-brand-soft/40 hover:text-brand transition-colors cursor-pointer disabled:opacity-50"
            >
              {prompt}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

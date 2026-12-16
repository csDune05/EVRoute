import { AlertCircle, CheckCircle2, MapPin, Navigation, Route, Sparkles } from 'lucide-react';
import { useMemo } from 'react';

import type { MapActionResponse, UiChatMessage } from '@/features/assistant/types/assistant.types';
import {
  parseAssistantReplyBlocks,
  parseInlineSegments,
} from '@/features/assistant/utils/assistantFormatting';
import type { TextInlineSegment } from '@/features/assistant/utils/assistantFormatting';
import { extractInteractiveStationsFromActions } from '@/features/assistant/utils/mapActionHelpers';
import { cn } from '@/shared/lib/cn';
import type { AiHighlightedStation } from '@/shared/map';

export interface AssistantMessageBubbleProps {
  message: UiChatMessage;
  isLatestAssistant: boolean;
  hasActiveRoute?: boolean;
  disabled?: boolean;
  onReplayMapAction: (action: MapActionResponse) => void;
  onSelectStation?: (station: AiHighlightedStation) => void;
  onRouteViaStation?: (station: AiHighlightedStation) => void;
  onSelectFollowUp: (prompt: string) => void;
}

function renderInlineSegments(segments: TextInlineSegment[]) {
  return segments.map((seg, idx) => {
    switch (seg.type) {
      case 'bold':
        return (
          <strong key={idx} className="font-semibold text-ink-primary">
            {seg.content}
          </strong>
        );
      case 'italic':
        return (
          <em key={idx} className="italic text-ink-secondary">
            {seg.content}
          </em>
        );
      case 'code':
        return (
          <span
            key={idx}
            className="rounded bg-surface-subtle px-1 py-0.5 text-[11px] font-medium text-ink-secondary"
          >
            {seg.content}
          </span>
        );
      default:
        return <span key={idx}>{seg.content}</span>;
    }
  });
}

export function AssistantMessageBubble({
  message,
  isLatestAssistant,
  hasActiveRoute = false,
  disabled = false,
  onReplayMapAction,
  onSelectStation,
  onRouteViaStation,
  onSelectFollowUp,
}: AssistantMessageBubbleProps) {
  const isUser = message.role === 'USER';
  const blocks = useMemo(
    () => (isUser ? [] : parseAssistantReplyBlocks(message.content)),
    [isUser, message.content],
  );
  const interactiveStationsByRank = useMemo(() => {
    if (isUser || message.mapActions.length === 0) {
      return new Map<number, AiHighlightedStation>();
    }
    const stations = extractInteractiveStationsFromActions(message.mapActions);

    return new Map(stations.map((station) => [station.rank, station]));
  }, [isUser, message.mapActions]);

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

      <div className="w-full rounded-2xl rounded-tl-md border border-border bg-canvas px-3 py-3 text-[13px] leading-relaxed text-ink-primary space-y-2">
        {blocks.map((block, blockIndex) => {
          if (block.type === 'heading') {
            return (
              <p
                key={blockIndex}
                className="pt-0.5 text-[13px] font-bold text-ink-primary leading-snug"
              >
                {renderInlineSegments(block.segments)}
              </p>
            );
          }

          if (block.type === 'group') {
            const { item } = block;
            const parsedBadgeRank = item.badge ? Number.parseInt(item.badge, 10) : Number.NaN;
            const linkedStation = Number.isInteger(parsedBadgeRank)
              ? (interactiveStationsByRank.get(parsedBadgeRank) ?? null)
              : null;

            return (
              <div
                key={blockIndex}
                className="rounded-xl border border-border/80 bg-surface px-3 py-2.5 shadow-[0_1px_2px_rgba(15,23,42,0.03)] space-y-1.5"
              >
                <div className="flex items-start gap-2">
                  {item.badge ? (
                    <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-brand-soft text-[11px] font-bold text-brand">
                      {item.badge}
                    </span>
                  ) : (
                    <span className="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-brand" />
                  )}
                  <p className="min-w-0 flex-1 text-[13px] font-semibold text-ink-primary leading-snug break-words">
                    {renderInlineSegments(item.titleSegments)}
                  </p>
                </div>

                {item.children.length > 0 && (
                  <div className="space-y-1 border-t border-border/60 pt-1.5 pl-2">
                    {item.children.map((childSegments, childIndex) => (
                      <div
                        key={childIndex}
                        className="flex items-start gap-2 text-[12px] leading-snug text-ink-secondary"
                      >
                        <span className="mt-1.5 h-1 w-1 shrink-0 rounded-full bg-ink-muted/70" />
                        <p className="min-w-0 flex-1 break-words">
                          {renderInlineSegments(childSegments)}
                        </p>
                      </div>
                    ))}
                  </div>
                )}

                {linkedStation && (onSelectStation || (hasActiveRoute && onRouteViaStation)) && (
                  <div className="flex flex-wrap items-center gap-1.5 border-t border-border/60 pt-2">
                    {onSelectStation && (
                      <button
                        type="button"
                        onClick={() => onSelectStation(linkedStation)}
                        className="inline-flex items-center gap-1 rounded-lg border border-brand/25 bg-brand-soft/60 px-2 py-1 text-[11px] font-semibold text-brand hover:bg-brand-soft transition-colors cursor-pointer"
                      >
                        <MapPin className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>Xem trên bản đồ</span>
                      </button>
                    )}

                    {hasActiveRoute && onRouteViaStation && (
                      <button
                        type="button"
                        disabled={disabled}
                        onClick={() => onRouteViaStation(linkedStation)}
                        className="inline-flex items-center gap-1 rounded-lg border border-route/30 bg-route-soft/60 px-2 py-1 text-[11px] font-semibold text-route hover:bg-route-soft transition-colors cursor-pointer disabled:opacity-50"
                      >
                        <Route className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>Ghé trạm này</span>
                      </button>
                    )}
                  </div>
                )}
              </div>
            );
          }

          if (block.type === 'table') {
            return (
              <div
                key={blockIndex}
                className="overflow-x-auto rounded-xl border border-border/80 bg-surface"
              >
                <table className="w-full border-collapse text-left text-[11.5px]">
                  <thead className="bg-surface-subtle text-ink-secondary">
                    <tr>
                      {block.headers.map((header, hIdx) => (
                        <th key={hIdx} className="px-2.5 py-1.5 font-semibold whitespace-nowrap">
                          {renderInlineSegments(parseInlineSegments(header))}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border/60">
                    {block.rows.map((row, rIdx) => (
                      <tr key={rIdx}>
                        {row.map((cell, cIdx) => (
                          <td key={cIdx} className="px-2.5 py-1.5 align-top text-ink-primary">
                            {renderInlineSegments(parseInlineSegments(cell))}
                          </td>
                        ))}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            );
          }

          if (block.type === 'bullet') {
            return (
              <div key={blockIndex} className="flex items-start gap-2 pl-0.5">
                <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-brand" />
                <p className="min-w-0 flex-1 break-words">
                  {renderInlineSegments(block.segments)}
                </p>
              </div>
            );
          }

          if (block.type === 'note') {
            return (
              <div
                key={blockIndex}
                className="rounded-xl border border-border/70 bg-surface-subtle/70 px-2.5 py-2 text-[11.5px] leading-relaxed text-ink-secondary"
              >
                {renderInlineSegments(block.segments)}
              </div>
            );
          }

          return (
            <p key={blockIndex} className="break-words">
              {renderInlineSegments(block.segments)}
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
            const isHighlight = action.type === 'HIGHLIGHT_STATIONS';

            return (
              <button
                key={`${action.type}-${index}`}
                type="button"
                onClick={() => onReplayMapAction(action)}
                className={cn(
                  'flex w-full items-center justify-between gap-2 rounded-xl border px-3 py-2 text-left text-xs font-semibold transition-colors cursor-pointer',
                  isHighlight
                    ? 'border-violet-300 bg-violet-50 text-violet-700 hover:bg-violet-100'
                    : 'border-brand/25 bg-brand-soft/60 text-brand hover:bg-brand-soft',
                )}
              >
                <span className="flex items-center gap-2 min-w-0">
                  {isRoute ? (
                    <Navigation className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                  ) : isHighlight ? (
                    <Sparkles className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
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

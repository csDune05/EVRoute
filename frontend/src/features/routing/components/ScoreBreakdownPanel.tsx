import { HelpCircle } from 'lucide-react';

import type {
  CriterionScore,
  StationCandidateSnapshot,
} from '@/features/routing/types/routing.types';
import { formatCriterionRawValue } from '@/features/routing/utils/routingHelpers';
import { CriterionDataStatus } from '@/shared/constants/evEnums';
import { RANKING_CRITERION_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';
import { formatScorePercent } from '@/shared/lib/formatters';

export interface ScoreBreakdownPanelProps {
  breakdown: CriterionScore[];
  station?: StationCandidateSnapshot;
  className?: string;
}

export function ScoreBreakdownPanel({
  breakdown,
  station,
  className,
}: ScoreBreakdownPanelProps) {
  return (
    <div className={cn('space-y-2 rounded-xl border border-border/80 bg-canvas p-2.5', className)}>
      <p className="ev-caption uppercase tracking-wide">Phân rã điểm đa tiêu chí</p>

      <div className="space-y-2">
        {breakdown.map((item) => {
          const isUnknown = item.dataStatus === CriterionDataStatus.UNKNOWN;
          const barWidthPercent = Math.round(Math.min(1, Math.max(0, item.normalizedScore)) * 100);
          const rawDisplay = formatCriterionRawValue(item, station);

          return (
            <div key={item.criterion} className="space-y-1">
              <div className="flex items-center justify-between gap-2 text-xs">
                <div className="flex items-center gap-1.5 min-w-0">
                  <span className="font-medium text-ink-primary truncate">
                    {RANKING_CRITERION_LABELS[item.criterion]}
                  </span>
                  <span className="ev-caption tabular-nums shrink-0">
                    ({formatScorePercent(item.weight)})
                  </span>
                </div>

                <div className="flex items-center gap-1.5 shrink-0">
                  {isUnknown ? (
                    <span className="inline-flex items-center gap-1 ev-caption ev-empty-value">
                      <HelpCircle className="h-3 w-3 shrink-0" aria-hidden="true" />
                      <span>Thiếu dữ liệu · trung tính 50%</span>
                    </span>
                  ) : (
                    <>
                      <span className="ev-caption tabular-nums text-ink-secondary">
                        {rawDisplay}
                      </span>
                      <span className="ev-metric text-brand">
                        {formatScorePercent(item.normalizedScore)}
                      </span>
                    </>
                  )}
                </div>
              </div>

              <div className="h-1.5 w-full overflow-hidden rounded-full bg-surface-subtle">
                <div
                  style={{ width: `${barWidthPercent}%` }}
                  className={cn(
                    'h-full rounded-full transition-all',
                    isUnknown ? 'bg-border-strong' : 'bg-brand',
                  )}
                />
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

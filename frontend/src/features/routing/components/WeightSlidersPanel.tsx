import { Sliders } from 'lucide-react';

import type { RankingWeights } from '@/features/routing/types/routing.types';
import { normalizeRankingWeights } from '@/features/routing/utils/routingHelpers';
import { RangeSlider } from '@/shared/components/ui';
import { RankingPriorityPreset } from '@/shared/constants/evEnums';
import { PRIORITY_PRESET_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';
import { formatScorePercent } from '@/shared/lib/formatters';

export interface WeightSlidersPanelProps {
  preset: RankingPriorityPreset;
  onPresetChange: (preset: RankingPriorityPreset) => void;
  customWeights: RankingWeights;
  onCustomWeightsChange: (weights: RankingWeights) => void;
}

const PRESET_OPTIONS: RankingPriorityPreset[] = [
  RankingPriorityPreset.BALANCED,
  RankingPriorityPreset.NEAREST,
  RankingPriorityPreset.FASTEST_ARRIVAL,
  RankingPriorityPreset.CHEAPEST,
  RankingPriorityPreset.HIGHEST_POWER,
  RankingPriorityPreset.MOST_AVAILABLE,
  RankingPriorityPreset.CUSTOM,
];

const WEIGHT_FIELDS: ReadonlyArray<{ key: keyof RankingWeights; label: string }> = [
  { key: 'distance', label: 'Khoảng cách' },
  { key: 'travelTime', label: 'Thời gian di chuyển' },
  { key: 'price', label: 'Mức giá' },
  { key: 'power', label: 'Công suất sạc' },
  { key: 'availability', label: 'Chỗ trống / Pin sẵn' },
];

export function WeightSlidersPanel({
  preset,
  onPresetChange,
  customWeights,
  onCustomWeightsChange,
}: WeightSlidersPanelProps) {
  const normalized = normalizeRankingWeights(customWeights);

  const handleWeightChange = (key: keyof RankingWeights, rawPercent: number) => {
    onCustomWeightsChange({
      ...customWeights,
      [key]: Number((rawPercent / 100).toFixed(2)),
    });
  };

  return (
    <div className="space-y-2">
      <p className="ev-label flex items-center gap-1.5 text-ink-secondary">
        <Sliders className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
        <span>Ưu tiên xếp hạng trạm</span>
      </p>

      <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
        {PRESET_OPTIONS.map((option) => {
          const isSelected = preset === option;

          return (
            <button
              key={option}
              type="button"
              onClick={() => onPresetChange(option)}
              aria-pressed={isSelected}
              className={cn(
                'inline-flex h-8 shrink-0 items-center rounded-full border px-3 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer',
                isSelected
                  ? 'border-brand bg-brand-soft text-brand font-semibold'
                  : 'border-border bg-canvas text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
              )}
            >
              {PRIORITY_PRESET_LABELS[option]}
            </button>
          );
        })}
      </div>

      {preset === RankingPriorityPreset.CUSTOM && (
        <div className="space-y-2.5 rounded-xl border border-border bg-canvas p-3">
          <div className="flex items-center justify-between gap-2">
            <span className="ev-caption">Điều chỉnh trọng số (tự chuẩn hóa)</span>
            <span className="ev-caption font-semibold text-brand tabular-nums shrink-0">
              Tổng 100%
            </span>
          </div>

          <div className="space-y-2.5">
            {WEIGHT_FIELDS.map((field) => (
              <RangeSlider
                key={field.key}
                label={field.label}
                min={0}
                max={100}
                step={5}
                value={Math.round(customWeights[field.key] * 100)}
                valueLabel={formatScorePercent(normalized[field.key])}
                onChange={(val) => handleWeightChange(field.key, val)}
              />
            ))}
          </div>
        </div>
      )}
    </div>
  );
}

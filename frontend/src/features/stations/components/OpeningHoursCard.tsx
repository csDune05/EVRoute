import { Clock } from 'lucide-react';

import type { DailyOpeningHours } from '@/features/stations/types/station.types';
import {
  formatDailyOpeningHours,
  getTodayDayOfWeek,
  ORDERED_DAYS_OF_WEEK,
} from '@/features/stations/utils/stationDetailHelpers';
import { OpeningStatusBadge } from '@/shared/components/domain';
import { Badge, Card } from '@/shared/components/ui';
import type { OpeningStatus } from '@/shared/constants/evEnums';
import { DAY_OF_WEEK_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';

export interface OpeningHoursCardProps {
  openingStatus: OpeningStatus;
  openingHoursKnown: boolean;
  openingHours: DailyOpeningHours[];
}

export function OpeningHoursCard({
  openingStatus,
  openingHoursKnown,
  openingHours,
}: OpeningHoursCardProps) {
  const today = getTodayDayOfWeek();
  const byDay = new Map(openingHours.map((entry) => [entry.dayOfWeek, entry]));

  return (
    <Card className="space-y-3">
      <div className="flex items-center justify-between gap-2">
        <h2 className="flex items-center gap-1.5 ev-title-card">
          <Clock className="h-4 w-4 text-brand" aria-hidden="true" />
          <span>Giờ hoạt động 7 ngày</span>
        </h2>

        <OpeningStatusBadge status={openingStatus} />
      </div>

      {!openingHoursKnown || openingHours.length === 0 ? (
        <p className="rounded-xl border border-border bg-canvas px-3 py-2.5 ev-meta ev-empty-value">
          Trạm chưa cập nhật lịch hoạt động cụ thể.
        </p>
      ) : (
        <ul className="divide-y divide-border/70 rounded-xl border border-border bg-canvas overflow-hidden">
          {ORDERED_DAYS_OF_WEEK.map((day) => {
            const isToday = day === today;
            const label = formatDailyOpeningHours(byDay.get(day));

            return (
              <li
                key={day}
                className={cn(
                  'flex items-center justify-between gap-3 px-3 py-2 text-xs',
                  isToday && 'bg-brand-soft/60',
                )}
              >
                <span
                  className={cn(
                    'flex items-center gap-1.5 font-medium',
                    isToday ? 'text-brand font-semibold' : 'text-ink-secondary',
                  )}
                >
                  <span>{DAY_OF_WEEK_LABELS[day]}</span>
                  {isToday && (
                    <Badge tone="brand" size="sm">
                      Hôm nay
                    </Badge>
                  )}
                </span>

                <span
                  className={cn(
                    'tabular-nums text-right',
                    isToday ? 'font-semibold text-ink-primary' : 'text-ink-primary',
                  )}
                >
                  {label}
                </span>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}

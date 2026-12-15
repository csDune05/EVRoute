import {
  ArrowLeft,
  BatteryCharging,
  ChevronDown,
  ChevronUp,
  Navigation,
  Sparkles,
} from 'lucide-react';
import { useState } from 'react';

import { BestStationTab } from '@/features/routing/components/BestStationTab';
import { PointToPointTab } from '@/features/routing/components/PointToPointTab';
import { TripPlannerTab } from '@/features/routing/components/TripPlannerTab';
import { Tabs } from '@/shared/components/ui';
import type { TabItem } from '@/shared/components/ui';
import { cn } from '@/shared/lib/cn';
import { useMapState } from '@/shared/map';
import type { RoutingModeTab } from '@/shared/map';

const ROUTING_TABS: TabItem<RoutingModeTab>[] = [
  {
    value: 'point-to-point',
    label: 'Điểm → Điểm',
    icon: <Navigation className="h-3.5 w-3.5" aria-hidden="true" />,
  },
  {
    value: 'best-station',
    label: 'Trạm tối ưu',
    icon: <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />,
  },
  {
    value: 'trip-planner',
    label: 'Kế hoạch hành trình',
    icon: <BatteryCharging className="h-3.5 w-3.5" aria-hidden="true" />,
  },
];

export function RoutingWorkspace() {
  const { isRoutingMode, routingTab, setRoutingTab, mapPickTarget, exitRoutingMode } =
    useMapState();
  const [isMobileCollapsed, setIsMobileCollapsed] = useState(false);

  if (!isRoutingMode || mapPickTarget !== null) {
    return null;
  }

  return (
    <aside
      aria-label="Bảng dẫn đường EVRoute"
      className={cn(
        'absolute top-3 inset-x-3 z-30 flex flex-col overflow-hidden rounded-2xl border border-border/90 bg-surface/98 shadow-xl backdrop-blur-md',
        isMobileCollapsed ? 'max-h-fit' : 'max-h-[78dvh]',
        'lg:inset-x-auto lg:left-4 lg:top-3 lg:bottom-4 lg:w-[432px] lg:max-h-none',
      )}
    >
      <div className="shrink-0 border-b border-border px-3 py-2.5 space-y-2">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5 min-w-0">
            <button
              type="button"
              onClick={exitRoutingMode}
              aria-label="Thoát chế độ dẫn đường"
              className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <ArrowLeft className="h-4.5 w-4.5" aria-hidden="true" />
            </button>
            <h2 className="ev-title-section truncate">Dẫn đường EV</h2>
          </div>

          <button
            type="button"
            onClick={() => setIsMobileCollapsed((prev) => !prev)}
            aria-label={isMobileCollapsed ? 'Mở rộng bảng dẫn đường' : 'Thu gọn để xem bản đồ'}
            className="inline-flex h-8 shrink-0 items-center gap-1 rounded-xl border border-border bg-canvas px-2.5 ev-caption font-semibold text-ink-secondary hover:bg-surface-subtle whitespace-nowrap lg:hidden cursor-pointer"
          >
            <span>{isMobileCollapsed ? 'Mở rộng' : 'Bản đồ'}</span>
            {isMobileCollapsed ? (
              <ChevronDown className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            ) : (
              <ChevronUp className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            )}
          </button>
        </div>

        <Tabs
          items={ROUTING_TABS}
          value={routingTab}
          onChange={setRoutingTab}
          fullWidth
          className="overflow-x-auto [scrollbar-width:none]"
        />
      </div>

      <div
        className={cn(
          'flex-1 overflow-y-auto p-3.5',
          isMobileCollapsed && 'hidden lg:block',
        )}
      >
        {routingTab === 'point-to-point' && <PointToPointTab />}
        {routingTab === 'best-station' && <BestStationTab />}
        {routingTab === 'trip-planner' && <TripPlannerTab />}
      </div>
    </aside>
  );
}

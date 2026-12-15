import { useQuery } from '@tanstack/react-query';
import {
  ArrowDownUp,
  Bike,
  Car,
  ChevronDown,
  ChevronUp,
  Clock,
  MapPin,
  Navigation,
  Route,
} from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';

import { calculatePointToPointRoute } from '@/features/routing/api/routingApi';
import { LocationFieldInput } from '@/features/routing/components/LocationFieldInput';
import { useRoutingSession } from '@/features/routing/context/routingSessionContext';
import { useVehicleProfiles } from '@/features/routing/hooks/useVehicleProfiles';
import { compactRouteSteps } from '@/features/routing/utils/routingHelpers';
import { ErrorBanner, Skeleton } from '@/shared/components/ui';
import { RouteObjective, VehicleProfileCode } from '@/shared/constants/evEnums';
import { ROUTE_OBJECTIVE_LABELS, VEHICLE_PROFILE_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';
import { formatDistance, formatDuration } from '@/shared/lib/formatters';
import { nextRouteFitVersion, useMapState } from '@/shared/map';

const OBJECTIVE_OPTIONS: RouteObjective[] = [RouteObjective.FASTEST, RouteObjective.SHORTEST];

export function PointToPointTab() {
  const {
    routingOrigin,
    setRoutingOrigin,
    routingDestination,
    setRoutingDestination,
    setMapPickTarget,
    setRouteOverlay,
  } = useMapState();
  const { pointToPointDraft, setPointToPointDraft } = useRoutingSession();

  const { vehicleProfile, objective } = pointToPointDraft;
  const [isStepsExpanded, setIsStepsExpanded] = useState(false);

  const vehicleProfilesQuery = useVehicleProfiles(true);
  const activeProfiles = useMemo(() => {
    const data = vehicleProfilesQuery.data?.filter((item) => item.active) ?? [];
    if (data.length > 0) {
      return data;
    }

    return [
      { id: 1, code: VehicleProfileCode.CAR, name: VEHICLE_PROFILE_LABELS.CAR, active: true },
      {
        id: 2,
        code: VehicleProfileCode.MOTORCYCLE,
        name: VEHICLE_PROFILE_LABELS.MOTORCYCLE,
        active: true,
      },
    ];
  }, [vehicleProfilesQuery.data]);

  const canCalculate = Boolean(routingOrigin && routingDestination);

  const routeQuery = useQuery({
    queryKey: [
      'routing',
      'point-to-point',
      routingOrigin?.latitude,
      routingOrigin?.longitude,
      routingDestination?.latitude,
      routingDestination?.longitude,
      vehicleProfile,
      objective,
    ],
    queryFn: ({ signal }) =>
      calculatePointToPointRoute(
        {
          origin: {
            latitude: routingOrigin!.latitude,
            longitude: routingOrigin!.longitude,
          },
          destination: {
            latitude: routingDestination!.latitude,
            longitude: routingDestination!.longitude,
          },
          vehicleProfile,
          objective,
          includeGeometry: true,
          includeSteps: true,
        },
        signal,
      ),
    enabled: canCalculate,
    staleTime: 60_000,
    retry: false,
  });

  useEffect(() => {
    if (!canCalculate || !routeQuery.data) {
      if (routingOrigin || routingDestination) {
        setRouteOverlay({
          origin: routingOrigin,
          destination: routingDestination,
          primaryLine: null,
          secondaryLines: [],
          rankedMarkers: [],
          fitVersion: 0,
        });
      } else {
        setRouteOverlay(null);
      }

      return;
    }

    setRouteOverlay({
      origin: routingOrigin,
      destination: routingDestination,
      primaryLine: routeQuery.data.geometry,
      secondaryLines: [],
      rankedMarkers: [],
      fitVersion: nextRouteFitVersion(),
    });
  }, [canCalculate, routeQuery.data, routingDestination, routingOrigin, setRouteOverlay]);

  const compactSteps = useMemo(
    () => compactRouteSteps(routeQuery.data?.steps ?? []),
    [routeQuery.data?.steps],
  );

  const handleSwap = () => {
    const prevOrigin = routingOrigin;
    setRoutingOrigin(routingDestination);
    setRoutingDestination(prevOrigin);
  };

  return (
    <div className="space-y-3">
      <div className="flex items-center gap-2">
        <div className="flex flex-col items-center justify-between self-stretch py-2.5 w-3.5 shrink-0">
          <span className="h-2.5 w-2.5 rounded-full border-2 border-brand bg-brand-soft" />
          <span className="my-1 w-0.5 flex-1 border-l border-dashed border-border-strong" />
          <MapPin className="h-3.5 w-3.5 text-route shrink-0" aria-hidden="true" />
        </div>

        <div className="flex flex-1 flex-col gap-2 min-w-0">
          <LocationFieldInput
            placeholder="Chọn điểm xuất phát..."
            ariaLabel="Điểm xuất phát"
            value={routingOrigin}
            onChange={setRoutingOrigin}
            onPickOnMap={() => setMapPickTarget('ORIGIN')}
            showCurrentLocation
          />

          <LocationFieldInput
            placeholder="Chọn điểm đến hoặc trạm sạc..."
            ariaLabel="Điểm đến"
            value={routingDestination}
            onChange={setRoutingDestination}
            onPickOnMap={() => setMapPickTarget('DESTINATION')}
            showCurrentLocation={false}
          />
        </div>

        <button
          type="button"
          onClick={handleSwap}
          aria-label="Đổi chiều điểm xuất phát và điểm đến"
          className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-border bg-canvas text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
        >
          <ArrowDownUp className="h-4 w-4" aria-hidden="true" />
        </button>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
        <div className="flex rounded-xl border border-border bg-canvas p-1 gap-1">
          {activeProfiles.map((profile) => {
            const isSelected = vehicleProfile === profile.code;

            return (
              <button
                key={profile.code}
                type="button"
                onClick={() =>
                  setPointToPointDraft((prev) => ({ ...prev, vehicleProfile: profile.code }))
                }
                aria-pressed={isSelected}
                className={cn(
                  'flex flex-1 min-h-8 items-center justify-center gap-1.5 rounded-lg px-2.5 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer',
                  isSelected
                    ? 'bg-surface text-brand font-semibold shadow-xs'
                    : 'text-ink-secondary hover:text-ink-primary',
                )}
              >
                {profile.code === VehicleProfileCode.CAR ? (
                  <Car className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                ) : (
                  <Bike className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                )}
                <span>{profile.code === VehicleProfileCode.CAR ? 'Ô tô điện' : 'Xe máy điện'}</span>
              </button>
            );
          })}
        </div>

        <div className="flex rounded-xl border border-border bg-canvas p-1 gap-1">
          {OBJECTIVE_OPTIONS.map((option) => {
            const isSelected = objective === option;

            return (
              <button
                key={option}
                type="button"
                onClick={() => setPointToPointDraft((prev) => ({ ...prev, objective: option }))}
                aria-pressed={isSelected}
                className={cn(
                  'flex flex-1 min-h-8 items-center justify-center rounded-lg px-2.5 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer',
                  isSelected
                    ? 'bg-surface text-route font-semibold shadow-xs'
                    : 'text-ink-secondary hover:text-ink-primary',
                )}
              >
                {ROUTE_OBJECTIVE_LABELS[option]}
              </button>
            );
          })}
        </div>
      </div>

      {!canCalculate ? (
        <div className="rounded-xl border border-dashed border-border-strong bg-canvas px-3.5 py-3 text-center">
          <p className="ev-meta">
            Chọn điểm xuất phát và điểm đích (hoặc chạm trực tiếp trên bản đồ) để tính tuyến đường
            thực tế Hà Nội.
          </p>
        </div>
      ) : routeQuery.isFetching ? (
        <div className="space-y-2 rounded-xl border border-border bg-canvas p-3">
          <Skeleton className="h-5 w-40" />
          <Skeleton className="h-4 w-full" />
        </div>
      ) : routeQuery.isError ? (
        <ErrorBanner
          error={routeQuery.error}
          onRetry={() => {
            void routeQuery.refetch();
          }}
        />
      ) : routeQuery.data ? (
        <div className="space-y-2.5 rounded-xl border border-route/30 bg-route-soft/45 p-3">
          <div className="grid grid-cols-2 divide-x divide-border/80">
            <div className="pr-3">
              <p className="ev-caption">Thời gian dự kiến</p>
              <p className="mt-0.5 flex items-center gap-1.5 text-[15px] font-semibold tabular-nums whitespace-nowrap text-route">
                <Clock className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>{formatDuration(routeQuery.data.summary.durationSeconds)}</span>
              </p>
            </div>

            <div className="pl-3">
              <p className="ev-caption">Quãng đường</p>
              <p className="mt-0.5 flex items-center gap-1.5 text-[15px] font-semibold tabular-nums whitespace-nowrap text-ink-primary">
                <Route className="h-4 w-4 shrink-0 text-brand" aria-hidden="true" />
                <span>{formatDistance(routeQuery.data.summary.distanceMeters)}</span>
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => setIsStepsExpanded((prev) => !prev)}
            className="flex w-full min-h-9 items-center justify-between gap-2 rounded-xl border border-border/80 bg-surface px-3 text-xs font-medium text-ink-primary hover:bg-surface-subtle cursor-pointer"
          >
            <span className="whitespace-nowrap">
              Lộ trình chi tiết ({compactSteps.length} đoạn đường)
            </span>
            {isStepsExpanded ? (
              <ChevronUp className="h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
            ) : (
              <ChevronDown className="h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
            )}
          </button>

          {isStepsExpanded && compactSteps.length > 0 && (
            <ol className="max-h-52 space-y-1.5 overflow-y-auto pt-0.5 pr-1">
              {compactSteps.map((segment, index) => (
                <li
                  key={segment.id}
                  className="flex items-center justify-between gap-2 rounded-lg bg-surface px-2.5 py-1.5 text-xs border border-border/60"
                >
                  <div className="flex items-center gap-2 min-w-0">
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-route-soft text-[10px] font-semibold tabular-nums text-route">
                      {index + 1}
                    </span>
                    <span className="truncate font-medium text-ink-primary">
                      {segment.roadLabel}
                    </span>
                  </div>
                  <span className="ev-caption tabular-nums whitespace-nowrap shrink-0">
                    {formatDistance(segment.distanceMeters)}
                  </span>
                </li>
              ))}
            </ol>
          )}
        </div>
      ) : (
        <div className="flex items-center gap-2 rounded-xl bg-canvas px-3 py-2 text-xs text-ink-muted">
          <Navigation className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Sẵn sàng dẫn đường.</span>
        </div>
      )}
    </div>
  );
}

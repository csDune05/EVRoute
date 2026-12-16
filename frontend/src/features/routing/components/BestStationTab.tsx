import {
  ArrowUpRight,
  Bike,
  Car,
  ChevronDown,
  ChevronUp,
  Clock,
  Route,
  SlidersHorizontal,
  Sparkles,
} from 'lucide-react';
import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';

import { LocationFieldInput } from '@/features/routing/components/LocationFieldInput';
import { ScoreBreakdownPanel } from '@/features/routing/components/ScoreBreakdownPanel';
import { WeightSlidersPanel } from '@/features/routing/components/WeightSlidersPanel';
import { useRoutingSession } from '@/features/routing/context/routingSessionContext';
import { useBestStationRoute } from '@/features/routing/hooks/useBestStationRoute';
import { useVehicleProfiles } from '@/features/routing/hooks/useVehicleProfiles';
import type {
  RankedStationRoute,
  StationCandidateFilter,
} from '@/features/routing/types/routing.types';
import { normalizeRankingWeights } from '@/features/routing/utils/routingHelpers';
import { isApiProblemError } from '@/shared/api/problemDetails';
import {
  AvailabilityBadge,
  PowerBadge,
  PriceDisplay,
  ServiceTypeChips,
} from '@/shared/components/domain';
import { Button, EmptyState, ErrorBanner, Skeleton } from '@/shared/components/ui';
import {
  ChargingCurrentType,
  RankingPriorityPreset,
  RouteObjective,
  StationServiceType,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import {
  PRIORITY_PRESET_LABELS,
  RANKING_CRITERION_LABELS,
  ROUTE_OBJECTIVE_LABELS,
  VEHICLE_PROFILE_LABELS,
} from '@/shared/constants/labels';
import { buildStationDetailPath } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import { formatDistance, formatDuration, formatScorePercent } from '@/shared/lib/formatters';
import { nextRouteFitVersion, useMapState } from '@/shared/map';

const RADIUS_OPTIONS = [3_000, 5_000, 10_000, 20_000] as const;

export function BestStationTab() {
  const navigate = useNavigate();
  const {
    routingOrigin,
    setRoutingOrigin,
    setMapPickTarget,
    setRouteOverlay,
    selectedRankedStationId,
    setSelectedRankedStationId,
  } = useMapState();
  const {
    bestStationDraft,
    setBestStationDraft,
    bestStationResult,
    setBestStationResult,
    expandedBreakdownId,
    setExpandedBreakdownId,
  } = useRoutingSession();

  const {
    vehicleProfile,
    routeObjective,
    searchRadiusMeters,
    preset,
    customWeights,
    serviceTypes,
    dcOnly,
    minPower60,
    openNow,
    requireAvailable,
  } = bestStationDraft;

  const [isCriteriaOpen, setIsCriteriaOpen] = useState(!bestStationResult);
  const [fitVersion, setFitVersion] = useState(() =>
    bestStationResult ? nextRouteFitVersion() : 0,
  );
  const [prevBestResult, setPrevBestResult] = useState(bestStationResult);
  if (bestStationResult !== prevBestResult) {
    setPrevBestResult(bestStationResult);
    if (bestStationResult) {
      setIsCriteriaOpen(false);
      setFitVersion(nextRouteFitVersion());
    }
  }
  const bestStationMutation = useBestStationRoute();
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

  const recommendations = useMemo(
    () => bestStationResult?.recommendations ?? [],
    [bestStationResult?.recommendations],
  );

  const activeRecommendation: RankedStationRoute | null = useMemo(() => {
    if (recommendations.length === 0) {
      return null;
    }

    return (
      recommendations.find((item) => item.station.stationId === selectedRankedStationId) ??
      recommendations[0] ??
      null
    );
  }, [recommendations, selectedRankedStationId]);

  useEffect(() => {
    if (!bestStationResult || recommendations.length === 0 || !activeRecommendation) {
      if (routingOrigin) {
        setRouteOverlay({
          origin: routingOrigin,
          destination: null,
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

    const activeId = activeRecommendation.station.stationId;
    const secondaryLines = recommendations
      .filter((item) => item.station.stationId !== activeId && item.geometry)
      .map((item) => ({
        id: item.station.stationId,
        rank: item.rank,
        geometry: item.geometry!,
      }));

    const rankedMarkers = recommendations.map((item) => ({
      id: item.station.stationId,
      rank: item.rank,
      name: item.station.name,
      location: item.station.location,
      isSelected: item.station.stationId === activeId,
    }));

    setRouteOverlay({
      origin: routingOrigin,
      destination: {
        ...activeRecommendation.station.location,
        label: activeRecommendation.station.name,
        stationId: activeId,
      },
      primaryLine: activeRecommendation.geometry,
      secondaryLines,
      rankedMarkers,
      fitVersion,
    });
  }, [
    activeRecommendation,
    bestStationResult,
    fitVersion,
    recommendations,
    routingOrigin,
    setRouteOverlay,
  ]);

  const toggleServiceType = (type: StationServiceType) => {
    setBestStationDraft((prev) => ({
      ...prev,
      serviceTypes: prev.serviceTypes.includes(type)
        ? prev.serviceTypes.filter((item) => item !== type)
        : [...prev.serviceTypes, type],
    }));
  };

  const runSearch = async (overrideRadius?: number) => {
    if (!routingOrigin) {
      return;
    }

    const effectiveRadius = overrideRadius ?? searchRadiusMeters;
    if (overrideRadius !== undefined) {
      setBestStationDraft((prev) => ({ ...prev, searchRadiusMeters: overrideRadius }));
    }

    const filters: StationCandidateFilter = {
      serviceTypes: serviceTypes.length > 0 ? serviceTypes : undefined,
      currentTypes: dcOnly ? [ChargingCurrentType.DC] : undefined,
      minPowerKw: minPower60 ? 60 : undefined,
      openNow,
      includeUnknownOpeningHours: true,
      requireKnownAvailability: requireAvailable,
      minAvailablePorts: requireAvailable ? 1 : undefined,
    };

    try {
      const response = await bestStationMutation.mutateAsync({
        origin: {
          latitude: routingOrigin.latitude,
          longitude: routingOrigin.longitude,
        },
        vehicleProfile,
        routeObjective,
        searchRadiusMeters: effectiveRadius,
        maxCandidates: 30,
        limit: 5,
        includeGeometry: true,
        filters,
        ranking: {
          priorityPreset: preset,
          weights:
            preset === RankingPriorityPreset.CUSTOM
              ? normalizeRankingWeights(customWeights)
              : undefined,
        },
      });

      setFitVersion(nextRouteFitVersion());
      setBestStationResult(response);
      const firstId = response.recommendations[0]?.station.stationId ?? null;
      setSelectedRankedStationId(firstId);
      setExpandedBreakdownId(firstId);
      setIsCriteriaOpen(false);
    } catch {
      setBestStationResult(null);
      setSelectedRankedStationId(null);
    }
  };

  const isNoStationError =
    bestStationMutation.isError &&
    isApiProblemError(bestStationMutation.error) &&
    bestStationMutation.error.code === 'NO_SUITABLE_STATION_FOUND';

  const criteriaSummary = `${vehicleProfile === VehicleProfileCode.CAR ? 'Ô tô' : 'Xe máy'} · ${formatDistance(searchRadiusMeters)} · ${PRIORITY_PRESET_LABELS[preset]}`;

  return (
    <div className="space-y-3">
      {bestStationResult && !isCriteriaOpen ? (
        <div className="flex items-center justify-between gap-2 rounded-xl border border-border bg-canvas px-3 py-2">
          <div className="min-w-0">
            <p className="ev-caption">Bộ tiêu chí đang áp dụng</p>
            <p className="ev-title-card truncate">{criteriaSummary}</p>
          </div>

          <button
            type="button"
            onClick={() => setIsCriteriaOpen(true)}
            className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-lg border border-border bg-surface px-2.5 text-xs font-semibold text-brand hover:bg-brand-soft/60 whitespace-nowrap cursor-pointer"
          >
            <SlidersHorizontal className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Chỉnh lọc</span>
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          <div className="space-y-1.5">
            <div className="flex items-center justify-between gap-2">
              <p className="ev-label text-ink-secondary">Điểm xuất phát của bạn</p>
              {bestStationResult && (
                <button
                  type="button"
                  onClick={() => setIsCriteriaOpen(false)}
                  className="ev-caption font-semibold text-route hover:underline whitespace-nowrap cursor-pointer"
                >
                  Ẩn bộ lọc
                </button>
              )}
            </div>
            <LocationFieldInput
              placeholder="Chọn điểm xuất phát..."
              ariaLabel="Điểm xuất phát tìm trạm tối ưu"
              value={routingOrigin}
              onChange={setRoutingOrigin}
              onPickOnMap={() => setMapPickTarget('ORIGIN')}
              showCurrentLocation
            />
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
                      setBestStationDraft((prev) => ({ ...prev, vehicleProfile: profile.code }))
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
                    <span>
                      {profile.code === VehicleProfileCode.CAR ? 'Ô tô điện' : 'Xe máy điện'}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="flex rounded-xl border border-border bg-canvas p-1 gap-1">
              {[RouteObjective.FASTEST, RouteObjective.SHORTEST].map((option) => (
                <button
                  key={option}
                  type="button"
                  onClick={() =>
                    setBestStationDraft((prev) => ({ ...prev, routeObjective: option }))
                  }
                  aria-pressed={routeObjective === option}
                  className={cn(
                    'flex flex-1 min-h-8 items-center justify-center rounded-lg px-2.5 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer',
                    routeObjective === option
                      ? 'bg-surface text-route font-semibold shadow-xs'
                      : 'text-ink-secondary hover:text-ink-primary',
                  )}
                >
                  {ROUTE_OBJECTIVE_LABELS[option]}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-1.5">
            <span className="ev-label block text-ink-secondary">Bán kính tìm kiếm</span>
            <div className="grid grid-cols-4 gap-1.5">
              {RADIUS_OPTIONS.map((radius) => (
                <button
                  key={radius}
                  type="button"
                  onClick={() =>
                    setBestStationDraft((prev) => ({ ...prev, searchRadiusMeters: radius }))
                  }
                  className={cn(
                    'inline-flex h-8 items-center justify-center rounded-xl border px-2 text-xs font-medium tabular-nums whitespace-nowrap cursor-pointer',
                    searchRadiusMeters === radius
                      ? 'border-brand bg-brand-soft text-brand font-semibold'
                      : 'border-border bg-canvas text-ink-secondary hover:bg-surface-subtle',
                  )}
                >
                  {formatDistance(radius)}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-1.5">
            <span className="ev-label block text-ink-secondary">Tiêu chí trạm</span>
            <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
              <FilterMiniChip
                label="Ô tô"
                isActive={serviceTypes.includes(StationServiceType.CAR_CHARGING)}
                onClick={() => toggleServiceType(StationServiceType.CAR_CHARGING)}
              />
              <FilterMiniChip
                label="Xe máy"
                isActive={serviceTypes.includes(StationServiceType.MOTORBIKE_CHARGING)}
                onClick={() => toggleServiceType(StationServiceType.MOTORBIKE_CHARGING)}
              />
              <FilterMiniChip
                label="Đổi pin"
                isActive={serviceTypes.includes(StationServiceType.BATTERY_SWAP)}
                onClick={() => toggleServiceType(StationServiceType.BATTERY_SWAP)}
              />
              <FilterMiniChip
                label="Sạc DC"
                isActive={dcOnly}
                onClick={() => setBestStationDraft((prev) => ({ ...prev, dcOnly: !prev.dcOnly }))}
              />
              <FilterMiniChip
                label="≥ 60 kW"
                isActive={minPower60}
                onClick={() =>
                  setBestStationDraft((prev) => ({ ...prev, minPower60: !prev.minPower60 }))
                }
              />
              <FilterMiniChip
                label="Đang mở"
                isActive={openNow}
                onClick={() => setBestStationDraft((prev) => ({ ...prev, openNow: !prev.openNow }))}
              />
              <FilterMiniChip
                label="Có chỗ trống"
                isActive={requireAvailable}
                onClick={() =>
                  setBestStationDraft((prev) => ({
                    ...prev,
                    requireAvailable: !prev.requireAvailable,
                  }))
                }
              />
            </div>
          </div>

          <WeightSlidersPanel
            preset={preset}
            onPresetChange={(nextPreset) =>
              setBestStationDraft((prev) => ({ ...prev, preset: nextPreset }))
            }
            customWeights={customWeights}
            onCustomWeightsChange={(nextWeights) =>
              setBestStationDraft((prev) => ({ ...prev, customWeights: nextWeights }))
            }
          />

          <Button
            variant="primary"
            size="md"
            fullWidth
            disabled={!routingOrigin}
            isLoading={bestStationMutation.isPending}
            leftIcon={<Sparkles className="h-4 w-4" />}
            onClick={() => void runSearch()}
          >
            Tìm trạm tối ưu
          </Button>
        </div>
      )}

      {bestStationMutation.isPending && (
        <div className="space-y-2 pt-1">
          <Skeleton className="h-24 w-full rounded-xl" />
          <Skeleton className="h-24 w-full rounded-xl" />
        </div>
      )}

      {bestStationMutation.isError && (
        <div className="space-y-2">
          <ErrorBanner error={bestStationMutation.error} onRetry={() => void runSearch()} />
          {isNoStationError && searchRadiusMeters < 20_000 && (
            <Button
              variant="secondary"
              size="sm"
              fullWidth
              onClick={() => void runSearch(20_000)}
            >
              Mở rộng bán kính lên 20 km & thử lại
            </Button>
          )}
        </div>
      )}

      {bestStationResult && !bestStationMutation.isPending && (
        <div className="space-y-2.5 border-t border-border pt-3">
          <div className="space-y-1.5">
            <div className="flex items-center justify-between gap-2">
              <p className="ev-title-card">Top {recommendations.length} trạm đề xuất</p>
              <span className="ev-caption tabular-nums whitespace-nowrap">
                Đã chấm {bestStationResult.evaluatedCandidateCount} ứng viên
              </span>
            </div>

            <div className="flex items-center gap-1 overflow-x-auto no-scrollbar pb-0.5">
              {(
                [
                  ['DISTANCE', bestStationResult.effectiveWeights.distance],
                  ['TRAVEL_TIME', bestStationResult.effectiveWeights.travelTime],
                  ['PRICE', bestStationResult.effectiveWeights.price],
                  ['POWER', bestStationResult.effectiveWeights.power],
                  ['AVAILABILITY', bestStationResult.effectiveWeights.availability],
                ] as const
              ).map(([criterion, weight]) => (
                <span
                  key={criterion}
                  className="shrink-0 rounded-md border border-border bg-canvas px-2 py-0.5 ev-caption tabular-nums whitespace-nowrap"
                >
                  {RANKING_CRITERION_LABELS[criterion]}: {formatScorePercent(weight)}
                </span>
              ))}
            </div>
          </div>

          {recommendations.length === 0 ? (
            <EmptyState
              title="Không có trạm đề xuất"
              description="Thử mở rộng bán kính hoặc giảm bớt tiêu chí lọc."
              className="py-6"
            />
          ) : (
            <div className="space-y-2">
              {recommendations.map((candidate) => {
                const station = candidate.station;
                const isSelected = activeRecommendation?.station.stationId === station.stationId;
                const isExpanded = expandedBreakdownId === station.stationId;

                return (
                  <div
                    key={station.stationId}
                    className={cn(
                      'rounded-xl border transition-colors',
                      isSelected
                        ? 'border-brand bg-brand-soft/35 shadow-xs'
                        : 'border-border bg-surface hover:bg-surface-subtle/50',
                    )}
                  >
                    <button
                      type="button"
                      onClick={() => setSelectedRankedStationId(station.stationId)}
                      className="w-full p-3 text-left space-y-2 cursor-pointer"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <div className="flex items-start gap-2 min-w-0 flex-1">
                          <span
                            className={cn(
                              'flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-xs font-semibold tabular-nums',
                              isSelected
                                ? 'bg-brand text-white'
                                : 'bg-surface-subtle text-ink-primary border border-border',
                            )}
                          >
                            {candidate.rank}
                          </span>
                          <div className="min-w-0 flex-1">
                            <p className="ev-title-card line-clamp-1">{station.name}</p>
                            <p className="ev-caption line-clamp-1 mt-0.5">{station.address}</p>
                          </div>
                        </div>

                        <span className="shrink-0 rounded-full bg-brand-soft px-2 py-0.5 ev-metric text-brand">
                          {formatScorePercent(candidate.totalScore)}
                        </span>
                      </div>

                      <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-xs">
                        <span className="inline-flex items-center gap-1 ev-metric text-route whitespace-nowrap">
                          <Clock className="h-3.5 w-3.5" aria-hidden="true" />
                          {formatDuration(candidate.route.durationSeconds)}
                        </span>
                        <span className="inline-flex items-center gap-1 ev-metric whitespace-nowrap">
                          <Route className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
                          {formatDistance(candidate.route.distanceMeters)}
                        </span>
                        <PriceDisplay
                          amount={station.effectivePriceAmount}
                          priceType={station.effectivePriceType}
                          currency={station.effectivePriceCurrency}
                        />
                      </div>

                      <div className="flex flex-wrap items-center gap-1.5">
                        <ServiceTypeChips serviceTypes={station.serviceTypes} />
                        <PowerBadge powerKw={station.maximumPowerKw} />
                        <AvailabilityBadge
                          state={station.availabilityState}
                          freshness={station.availabilityFreshness}
                          availableCount={
                            station.totalAvailablePorts ?? station.totalReadyBatteries
                          }
                          size="sm"
                        />
                      </div>
                    </button>

                    <div className="flex items-center justify-between gap-2 border-t border-border/70 px-3 py-1.5">
                      <button
                        type="button"
                        onClick={() =>
                          setExpandedBreakdownId(isExpanded ? null : station.stationId)
                        }
                        className="inline-flex h-7 items-center gap-1 ev-caption text-ink-secondary hover:text-ink-primary whitespace-nowrap cursor-pointer"
                      >
                        <span>Giải thích điểm số</span>
                        {isExpanded ? (
                          <ChevronUp className="h-3.5 w-3.5" aria-hidden="true" />
                        ) : (
                          <ChevronDown className="h-3.5 w-3.5" aria-hidden="true" />
                        )}
                      </button>

                      <button
                        type="button"
                        onClick={() => navigate(buildStationDetailPath(station.stationId))}
                        className="inline-flex h-7 items-center gap-1 ev-caption font-semibold text-route hover:underline whitespace-nowrap cursor-pointer"
                      >
                        <span>Chi tiết trạm</span>
                        <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                      </button>
                    </div>

                    {isExpanded && (
                      <div className="px-3 pb-3">
                        <ScoreBreakdownPanel
                          breakdown={candidate.scoreBreakdown}
                          station={station}
                        />
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}
    </div>
  );
}

interface FilterMiniChipProps {
  label: string;
  isActive: boolean;
  onClick: () => void;
}

function FilterMiniChip({ label, isActive, onClick }: FilterMiniChipProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={isActive}
      className={cn(
        'inline-flex h-8 shrink-0 items-center rounded-full border px-3 text-xs font-medium whitespace-nowrap transition-colors cursor-pointer',
        isActive
          ? 'border-brand bg-brand text-white font-semibold'
          : 'border-border bg-surface text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary',
      )}
    >
      {label}
    </button>
  );
}

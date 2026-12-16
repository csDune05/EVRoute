import {
  AlertTriangle,
  ArrowDownUp,
  ArrowUpRight,
  BatteryCharging,
  Bike,
  Car,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  MapPin,
  Route,
  Settings2,
  SlidersHorizontal,
  Star,
  UserCircle,
  Zap,
} from 'lucide-react';
import { Fragment, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';

import { useAuth, useUserVehicles } from '@/features/auth';
import { LocationFieldInput } from '@/features/routing/components/LocationFieldInput';
import { ScoreBreakdownPanel } from '@/features/routing/components/ScoreBreakdownPanel';
import { useRoutingSession } from '@/features/routing/context/routingSessionContext';
import { usePlanEvTrip } from '@/features/routing/hooks/usePlanEvTrip';
import type {
  PlannedChargingStop,
  StationCandidateFilter,
} from '@/features/routing/types/routing.types';
import {
  estimateRemainingRangeKm,
  mapPresetToTripPatch,
  mapUserVehicleToTripPatch,
  validateTripEnergyDraft,
} from '@/features/routing/utils/tripPlannerHelpers';
import { isApiProblemError } from '@/shared/api/problemDetails';
import { SocProgressBar } from '@/shared/components/domain';
import { Badge, Button, ErrorBanner, RangeSlider, Select } from '@/shared/components/ui';
import {
  RankingPriorityPreset,
  RouteObjective,
  StationServiceType,
  VehicleProfileCode,
} from '@/shared/constants/evEnums';
import {
  getConnectorOptionsForProfile,
  getDefaultPresetForProfile,
  getPresetsForProfile,
  VN_EV_VEHICLE_PRESETS,
} from '@/shared/constants/evVehiclePresets';
import { ROUTE_OBJECTIVE_LABELS, VEHICLE_PROFILE_LABELS } from '@/shared/constants/labels';
import { buildStationDetailPath } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import {
  formatDistance,
  formatDuration,
  formatEnergyKwh,
  formatPowerKw,
  formatSocPercent,
} from '@/shared/lib/formatters';
import { nextRouteFitVersion, useMapState } from '@/shared/map';

const CORRIDOR_BUFFER_OPTIONS = [1_500, 3_000, 6_000, 10_000] as const;
const MAX_STOPS_OPTIONS = [1, 2, 3, 5] as const;

export function TripPlannerTab() {
  const navigate = useNavigate();
  const { isAuthenticated, openAuthModal, openProfileModal } = useAuth();
  const { vehicles, defaultVehicle, isLoading: isLoadingVehicles } = useUserVehicles();
  const {
    routingOrigin,
    setRoutingOrigin,
    routingDestination,
    setRoutingDestination,
    setMapPickTarget,
    setRouteOverlay,
    setSelectedStationId,
    flyToPoint,
  } = useMapState();
  const {
    tripPlannerDraft,
    setTripPlannerDraft,
    tripPlanResult,
    setTripPlanResult,
  } = useRoutingSession();

  const [isFormOpen, setIsFormOpen] = useState(!tripPlanResult);
  const [isAdvancedOpen, setIsAdvancedOpen] = useState(false);
  const [isPresetCatalogOpen, setIsPresetCatalogOpen] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [expandedStopOrder, setExpandedStopOrder] = useState<number | null>(null);
  const [fitVersion, setFitVersion] = useState(() =>
    tripPlanResult ? nextRouteFitVersion() : 0,
  );
  const [prevTripResult, setPrevTripResult] = useState(tripPlanResult);
  if (tripPlanResult !== prevTripResult) {
    setPrevTripResult(tripPlanResult);
    if (tripPlanResult) {
      setIsFormOpen(false);
      setFitVersion(nextRouteFitVersion());
    }
  }

  const planTripMutation = usePlanEvTrip();

  // Tự động ưu tiên xe cá nhân mặc định khi đã đăng nhập mà người dùng chưa chọn tay/mẫu khác.
  const activeUserVehicle = useMemo(() => {
    if (!isAuthenticated || vehicles.length === 0) {
      return null;
    }

    if (tripPlannerDraft.vehicleSource === 'auto') {
      return defaultVehicle;
    }

    if (tripPlannerDraft.vehicleSource === 'user-vehicle') {
      return (
        vehicles.find((item) => item.id === tripPlannerDraft.selectedUserVehicleId) ??
        defaultVehicle
      );
    }

    return null;
  }, [
    defaultVehicle,
    isAuthenticated,
    tripPlannerDraft.selectedUserVehicleId,
    tripPlannerDraft.vehicleSource,
    vehicles,
  ]);

  const effectiveDraft = useMemo(() => {
    if (activeUserVehicle) {
      return {
        ...tripPlannerDraft,
        ...mapUserVehicleToTripPatch(activeUserVehicle),
      };
    }

    return tripPlannerDraft;
  }, [activeUserVehicle, tripPlannerDraft]);

  const matchingUserVehicles = useMemo(
    () =>
      vehicles.filter((item) => item.vehicleProfileCode === effectiveDraft.vehicleProfile),
    [effectiveDraft.vehicleProfile, vehicles],
  );

  const matchingPresets = useMemo(
    () => getPresetsForProfile(effectiveDraft.vehicleProfile),
    [effectiveDraft.vehicleProfile],
  );

  const carPresetCount = useMemo(
    () => getPresetsForProfile(VehicleProfileCode.CAR).length,
    [],
  );
  const motorcyclePresetCount = useMemo(
    () => getPresetsForProfile(VehicleProfileCode.MOTORCYCLE).length,
    [],
  );

  const connectorOptions = useMemo(
    () => getConnectorOptionsForProfile(effectiveDraft.vehicleProfile),
    [effectiveDraft.vehicleProfile],
  );

  const activeVehicleName = useMemo(() => {
    if (activeUserVehicle) {
      return activeUserVehicle.nickname;
    }

    if (effectiveDraft.selectedPresetId) {
      const preset = VN_EV_VEHICLE_PRESETS.find(
        (item) =>
          item.id === effectiveDraft.selectedPresetId &&
          item.vehicleProfileCode === effectiveDraft.vehicleProfile,
      );
      if (preset) {
        return preset.name;
      }
    }

    return `${VEHICLE_PROFILE_LABELS[effectiveDraft.vehicleProfile]} tùy chỉnh`;
  }, [activeUserVehicle, effectiveDraft.selectedPresetId, effectiveDraft.vehicleProfile]);

  const estimatedRangeKm = useMemo(
    () =>
      estimateRemainingRangeKm(
        effectiveDraft.batteryCapacityKwh,
        effectiveDraft.currentSocPercent,
        effectiveDraft.consumptionKwhPer100Km,
      ),
    [
      effectiveDraft.batteryCapacityKwh,
      effectiveDraft.consumptionKwhPer100Km,
      effectiveDraft.currentSocPercent,
    ],
  );

  useEffect(() => {
    if (!tripPlanResult) {
      if (routingOrigin || routingDestination) {
        setRouteOverlay({
          origin: routingOrigin,
          destination: routingDestination,
          primaryLine: null,
          secondaryLines: [],
          rankedMarkers: [],
          tripLegs: [],
          chargingStopMarkers: [],
          fitVersion: 0,
        });
      } else {
        setRouteOverlay(null);
      }

      return;
    }

    const tripLegs = tripPlanResult.legs
      .filter((leg) => Boolean(leg.geometry))
      .map((leg) => ({
        legIndex: leg.legIndex,
        geometry: leg.geometry!,
      }));

    const chargingStopMarkers = tripPlanResult.chargingStops.map((stop) => ({
      stopOrder: stop.stopOrder,
      stationId: stop.station.stationId,
      name: stop.station.name,
      location: stop.station.location,
      arrivalSocPercent: stop.arrivalSocPercent,
      targetSocPercent: stop.targetSocPercent,
      estimatedChargingSeconds: stop.estimatedChargingSeconds,
    }));

    setRouteOverlay({
      origin: routingOrigin,
      destination: routingDestination,
      primaryLine: null,
      secondaryLines: [],
      rankedMarkers: [],
      tripLegs,
      chargingStopMarkers,
      fitVersion,
    });
  }, [fitVersion, routingDestination, routingOrigin, setRouteOverlay, tripPlanResult]);

  const handleSwapEndpoints = () => {
    const prevOrigin = routingOrigin;
    setRoutingOrigin(routingDestination);
    setRoutingDestination(prevOrigin);
  };

  const handleVehicleProfileSwitch = (nextProfile: VehicleProfileCode) => {
    setValidationError(null);

    if (isAuthenticated) {
      const matchingPersonal = vehicles.filter(
        (item) => item.vehicleProfileCode === nextProfile,
      );
      const preferredPersonal =
        matchingPersonal.find((item) => item.isDefault) ?? matchingPersonal[0] ?? null;

      if (preferredPersonal) {
        setTripPlannerDraft((prev) => ({
          ...prev,
          ...mapUserVehicleToTripPatch(preferredPersonal),
        }));

        return;
      }
    }

    const fallbackPreset = getDefaultPresetForProfile(nextProfile);
    setTripPlannerDraft((prev) => ({
      ...prev,
      ...mapPresetToTripPatch(fallbackPreset),
    }));
  };

  const handleManualFieldUpdate = (patch: Partial<typeof tripPlannerDraft>) => {
    setValidationError(null);
    const isSpecOverride =
      patch.batteryCapacityKwh !== undefined ||
      patch.consumptionKwhPer100Km !== undefined ||
      patch.preferredConnectorCode !== undefined ||
      patch.maxVehicleChargePowerKw !== undefined;

    setTripPlannerDraft((prev) => ({
      ...effectiveDraft,
      ...prev,
      ...patch,
      vehicleSource: isSpecOverride ? 'manual' : prev.vehicleSource,
      selectedPresetId: isSpecOverride ? null : prev.selectedPresetId,
      selectedUserVehicleId: isSpecOverride ? null : prev.selectedUserVehicleId,
    }));
  };

  const runTripPlan = async (overrides?: {
    corridorBufferMeters?: number;
    currentSocPercent?: number;
  }) => {
    if (!routingOrigin || !routingDestination) {
      setValidationError('Vui lòng chọn đầy đủ điểm xuất phát và điểm đích.');

      return;
    }

    const candidateDraft = {
      ...effectiveDraft,
      corridorBufferMeters:
        overrides?.corridorBufferMeters ?? effectiveDraft.corridorBufferMeters,
      currentSocPercent: overrides?.currentSocPercent ?? effectiveDraft.currentSocPercent,
    };

    if (overrides) {
      setTripPlannerDraft((prev) => ({
        ...prev,
        ...overrides,
      }));
    }

    const check = validateTripEnergyDraft(candidateDraft);
    if (!check.valid) {
      setValidationError(check.errorMessage);

      return;
    }

    setValidationError(null);

    const serviceTypes: StationServiceType[] =
      candidateDraft.vehicleProfile === VehicleProfileCode.CAR
        ? [StationServiceType.CAR_CHARGING]
        : [StationServiceType.MOTORBIKE_CHARGING, StationServiceType.BATTERY_SWAP];

    const stationFilters: StationCandidateFilter = {
      serviceTypes,
      connectorTypeCodes: candidateDraft.preferredConnectorCode
        ? [candidateDraft.preferredConnectorCode]
        : undefined,
      openNow: candidateDraft.openNow,
      includeUnknownOpeningHours: true,
    };

    try {
      const response = await planTripMutation.mutateAsync({
        origin: {
          latitude: routingOrigin.latitude,
          longitude: routingOrigin.longitude,
        },
        destination: {
          latitude: routingDestination.latitude,
          longitude: routingDestination.longitude,
        },
        vehicleProfile: candidateDraft.vehicleProfile,
        routeObjective: candidateDraft.routeObjective,
        vehicleEnergy: {
          batteryCapacityKwh: candidateDraft.batteryCapacityKwh,
          currentSocPercent: candidateDraft.currentSocPercent,
          minArrivalSocPercent: candidateDraft.minArrivalSocPercent,
          targetChargeSocPercent: candidateDraft.targetChargeSocPercent,
          consumptionKwhPer100Km: candidateDraft.consumptionKwhPer100Km,
          maxVehicleChargePowerKw: candidateDraft.maxVehicleChargePowerKw,
        },
        corridorBufferMeters: candidateDraft.corridorBufferMeters,
        maxStops: candidateDraft.maxStops,
        includeGeometry: true,
        stationFilters,
        ranking: {
          priorityPreset: candidateDraft.rankingPreset,
        },
      });

      setFitVersion(nextRouteFitVersion());
      setTripPlanResult(response);
      setExpandedStopOrder(null);
      setIsFormOpen(false);
    } catch {
      setTripPlanResult(null);
    }
  };

  const isUnreachableBatteryError =
    planTripMutation.isError &&
    isApiProblemError(planTripMutation.error) &&
    planTripMutation.error.code === 'UNREACHABLE_WITH_BATTERY';

  const handleFocusStopOnMap = (stop: PlannedChargingStop) => {
    setSelectedStationId(stop.station.stationId);
    flyToPoint(stop.station.location, { zoom: 15 });
  };

  const compactSummaryText = `${activeVehicleName} · Pin ${Math.round(effectiveDraft.currentSocPercent)}% · ${ROUTE_OBJECTIVE_LABELS[effectiveDraft.routeObjective]}`;

  return (
    <div className="space-y-3">
      {tripPlanResult && !isFormOpen ? (
        <div className="flex items-center justify-between gap-2 rounded-xl border border-border bg-canvas px-3 py-2">
          <div className="min-w-0">
            <p className="ev-caption">Cấu hình hành trình</p>
            <p className="ev-title-card truncate">{compactSummaryText}</p>
          </div>
          <button
            type="button"
            onClick={() => setIsFormOpen(true)}
            className="inline-flex h-8 shrink-0 items-center gap-1.5 rounded-lg border border-border bg-surface px-2.5 text-xs font-semibold text-brand hover:bg-brand-soft/60 whitespace-nowrap cursor-pointer"
          >
            <SlidersHorizontal className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Chỉnh</span>
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          {/* Điểm xuất phát & điểm đích */}
          <div className="flex items-center gap-2">
            <div className="flex flex-col items-center justify-between self-stretch py-2.5 w-3.5 shrink-0">
              <span className="h-2.5 w-2.5 rounded-full border-2 border-brand bg-brand-soft" />
              <span className="my-1 w-0.5 flex-1 border-l border-dashed border-border-strong" />
              <MapPin className="h-3.5 w-3.5 text-route shrink-0" aria-hidden="true" />
            </div>

            <div className="flex flex-1 flex-col gap-2 min-w-0">
              <LocationFieldInput
                placeholder="Chọn điểm xuất phát..."
                ariaLabel="Điểm xuất phát hành trình"
                value={routingOrigin}
                onChange={setRoutingOrigin}
                onPickOnMap={() => setMapPickTarget('ORIGIN')}
                showCurrentLocation
              />

              <LocationFieldInput
                placeholder="Chọn điểm đích đến..."
                ariaLabel="Điểm đích hành trình"
                value={routingDestination}
                onChange={setRoutingDestination}
                onPickOnMap={() => setMapPickTarget('DESTINATION')}
              />
            </div>

            <button
              type="button"
              onClick={handleSwapEndpoints}
              aria-label="Đảo chiều điểm xuất phát và điểm đích"
              className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-border bg-canvas text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
            >
              <ArrowDownUp className="h-4 w-4" aria-hidden="true" />
            </button>
          </div>

          {/* Chọn loại phương tiện & xe điện đồng bộ (không bao giờ xung đột Ô tô / Xe máy) */}
          <div className="space-y-2 rounded-xl border border-border bg-canvas p-2.5">
            <div className="flex items-center justify-between gap-2">
              <span className="ev-label flex items-center gap-1.5">
                {effectiveDraft.vehicleProfile === VehicleProfileCode.CAR ? (
                  <Car className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
                ) : (
                  <Bike className="h-3.5 w-3.5 text-route" aria-hidden="true" />
                )}
                <span>
                  {isAuthenticated && matchingUserVehicles.length > 0
                    ? 'Xe của tôi'
                    : 'Phương tiện & Mẫu xe'}
                </span>
              </span>

              {isAuthenticated ? (
                <button
                  type="button"
                  onClick={() => openProfileModal('vehicles')}
                  className="inline-flex items-center gap-1 text-[11px] font-semibold text-brand hover:underline whitespace-nowrap cursor-pointer"
                >
                  <Settings2 className="h-3 w-3" aria-hidden="true" />
                  <span>Quản lý xe</span>
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() =>
                    openAuthModal({
                      tab: 'login',
                      promptMessage:
                        'Đăng nhập để lưu danh sách xe điện cá nhân và chọn nhanh khi lập kế hoạch hành trình.',
                    })
                  }
                  className="inline-flex items-center gap-1 text-[11px] font-semibold text-brand hover:underline whitespace-nowrap cursor-pointer"
                >
                  <UserCircle className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Đăng nhập lưu xe</span>
                </button>
              )}
            </div>

            <div className="grid grid-cols-2 rounded-xl border border-border bg-surface-subtle p-1">
              {[VehicleProfileCode.CAR, VehicleProfileCode.MOTORCYCLE].map((code) => {
                const active = effectiveDraft.vehicleProfile === code;
                const count =
                  code === VehicleProfileCode.CAR ? carPresetCount : motorcyclePresetCount;

                return (
                  <button
                    key={code}
                    type="button"
                    onClick={() => handleVehicleProfileSwitch(code)}
                    className={cn(
                      'inline-flex h-8 items-center justify-center gap-1.5 rounded-lg text-xs font-semibold transition-all whitespace-nowrap cursor-pointer',
                      active
                        ? 'bg-surface text-brand shadow-xs'
                        : 'text-ink-secondary hover:text-ink-primary',
                    )}
                  >
                    {code === VehicleProfileCode.CAR ? (
                      <Car className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                    ) : (
                      <Bike className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                    )}
                    <span>
                      {code === VehicleProfileCode.CAR ? 'Ô tô điện' : 'Xe máy điện'} ({count})
                    </span>
                  </button>
                );
              })}
            </div>

            {isAuthenticated && matchingUserVehicles.length > 0 && (
              <div className="space-y-1.5">
                <div className="flex items-center gap-1.5 overflow-x-auto pb-0.5 [scrollbar-width:none]">
                  {matchingUserVehicles.map((vehicle) => {
                    const selected = activeUserVehicle?.id === vehicle.id;

                    return (
                      <button
                        key={vehicle.id}
                        type="button"
                        onClick={() =>
                          setTripPlannerDraft((prev) => ({
                            ...prev,
                            ...mapUserVehicleToTripPatch(vehicle),
                          }))
                        }
                        className={cn(
                          'inline-flex h-8 shrink-0 items-center gap-1.5 rounded-full border px-3 text-xs font-semibold transition-all whitespace-nowrap cursor-pointer',
                          selected
                            ? 'border-brand bg-brand-soft text-brand'
                            : 'border-border bg-surface text-ink-secondary hover:border-border-strong hover:text-ink-primary',
                        )}
                      >
                        {vehicle.isDefault && (
                          <Star className="h-3 w-3 fill-current shrink-0" aria-hidden="true" />
                        )}
                        <span>{vehicle.nickname}</span>
                      </button>
                    );
                  })}
                </div>

                <button
                  type="button"
                  onClick={() => setIsPresetCatalogOpen((prev) => !prev)}
                  className="inline-flex items-center gap-1 text-[11px] font-semibold text-ink-secondary hover:text-brand cursor-pointer"
                >
                  <span>
                    {isPresetCatalogOpen
                      ? 'Ẩn danh mục mẫu xe phổ biến'
                      : `Hoặc chọn từ ${matchingPresets.length} mẫu xe phổ biến`}
                  </span>
                  {isPresetCatalogOpen ? (
                    <ChevronUp className="h-3 w-3" aria-hidden="true" />
                  ) : (
                    <ChevronDown className="h-3 w-3" aria-hidden="true" />
                  )}
                </button>
              </div>
            )}

            {(!isAuthenticated || matchingUserVehicles.length === 0 || isPresetCatalogOpen) && (
              <div className="space-y-1.5">
                {isAuthenticated && !isLoadingVehicles && matchingUserVehicles.length === 0 && (
                  <p className="ev-caption">
                    Chưa có{' '}
                    {effectiveDraft.vehicleProfile === VehicleProfileCode.CAR
                      ? 'ô tô điện'
                      : 'xe máy điện'}{' '}
                    cá nhân — chọn nhanh mẫu bên dưới hoặc bấm{' '}
                    <button
                      type="button"
                      onClick={() => openProfileModal('vehicles')}
                      className="font-semibold text-brand underline cursor-pointer"
                    >
                      Quản lý xe
                    </button>
                    .
                  </p>
                )}

                <div className="grid grid-cols-2 gap-1.5 max-h-36 overflow-y-auto pr-0.5">
                  {matchingPresets.map((preset) => {
                    const selected =
                      !activeUserVehicle && effectiveDraft.selectedPresetId === preset.id;

                    return (
                      <button
                        key={preset.id}
                        type="button"
                        onClick={() =>
                          setTripPlannerDraft((prev) => ({
                            ...prev,
                            ...mapPresetToTripPatch(preset),
                          }))
                        }
                        className={cn(
                          'flex flex-col items-start rounded-xl border px-2.5 py-1.5 text-left transition-all cursor-pointer',
                          selected
                            ? 'border-brand bg-brand-soft/65 text-brand'
                            : 'border-border bg-surface text-ink-primary hover:border-brand/40 hover:bg-brand-soft/30',
                        )}
                      >
                        <span className="text-xs font-semibold truncate w-full">
                          {preset.shortName}
                        </span>
                        <span className="text-[10.5px] text-ink-muted tabular-nums truncate w-full">
                          {preset.batteryCapacityKwh} kWh · {preset.consumptionKwhPer100Km} kWh/100km
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            )}

            <p className="ev-caption tabular-nums">
              {activeVehicleName} · {effectiveDraft.batteryCapacityKwh} kWh ·{' '}
              {effectiveDraft.consumptionKwhPer100Km} kWh/100km
              {effectiveDraft.preferredConnectorCode
                ? ` · ${effectiveDraft.preferredConnectorCode}`
                : ''}
            </p>
          </div>

          {/* Mức pin hiện tại & mục tiêu */}
          <div className="space-y-2.5 rounded-xl border border-border bg-surface p-3">
            <SocProgressBar
              socPercent={effectiveDraft.currentSocPercent}
              label={
                estimatedRangeKm !== null
                  ? `Pin xuất phát (~${Math.round(estimatedRangeKm)} km)`
                  : 'Pin xuất phát'
              }
            />

            <RangeSlider
              label="Điều chỉnh pin hiện tại"
              min={5}
              max={100}
              step={1}
              value={effectiveDraft.currentSocPercent}
              valueLabel={`${Math.round(effectiveDraft.currentSocPercent)}%`}
              onChange={(value) =>
                setTripPlannerDraft((prev) => ({
                  ...prev,
                  currentSocPercent: value,
                }))
              }
            />

            <div className="grid grid-cols-2 gap-2.5 pt-0.5">
              <label className="space-y-1">
                <span className="ev-caption font-semibold text-ink-secondary block">
                  Pin tối thiểu (%)
                </span>
                <input
                  type="number"
                  min={5}
                  max={80}
                  step={1}
                  value={effectiveDraft.minArrivalSocPercent}
                  onChange={(event) =>
                    setTripPlannerDraft((prev) => ({
                      ...prev,
                      minArrivalSocPercent: Number(event.target.value),
                    }))
                  }
                  className="h-9 w-full rounded-xl border border-border bg-canvas px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                />
              </label>

              <label className="space-y-1">
                <span className="ev-caption font-semibold text-ink-secondary block">
                  Sạc mục tiêu (%)
                </span>
                <input
                  type="number"
                  min={20}
                  max={100}
                  step={5}
                  value={effectiveDraft.targetChargeSocPercent}
                  onChange={(event) =>
                    setTripPlannerDraft((prev) => ({
                      ...prev,
                      targetChargeSocPercent: Number(event.target.value),
                    }))
                  }
                  className="h-9 w-full rounded-xl border border-border bg-canvas px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none focus:ring-2 focus:ring-brand/20"
                />
              </label>
            </div>
          </div>

          {/* Tùy chỉnh nâng cao (thu gọn mặc định để mobile thoáng) */}
          <div className="rounded-xl border border-border bg-canvas">
            <button
              type="button"
              onClick={() => setIsAdvancedOpen((prev) => !prev)}
              className={cn(
                'flex w-full items-center justify-between gap-2 px-3 py-2 text-left hover:bg-surface-subtle/60 cursor-pointer',
                isAdvancedOpen ? 'rounded-t-xl' : 'rounded-xl',
              )}
            >
              <span className="ev-caption font-semibold text-ink-secondary truncate">
                Tùy chỉnh xe & hành lang · {formatDistance(effectiveDraft.corridorBufferMeters)} ·
                Tối đa {effectiveDraft.maxStops} chặng sạc
              </span>
              {isAdvancedOpen ? (
                <ChevronUp className="h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
              ) : (
                <ChevronDown className="h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
              )}
            </button>

            {isAdvancedOpen && (
              <div className="space-y-3 rounded-b-xl border-t border-border p-3 bg-surface">
                <div className="space-y-1">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Tối ưu tuyến đường ({VEHICLE_PROFILE_LABELS[effectiveDraft.vehicleProfile]})
                  </span>
                  <div className="grid grid-cols-2 rounded-xl border border-border bg-surface-subtle p-1">
                    {[RouteObjective.FASTEST, RouteObjective.SHORTEST].map((obj) => {
                      const active = effectiveDraft.routeObjective === obj;

                      return (
                        <button
                          key={obj}
                          type="button"
                          onClick={() =>
                            setTripPlannerDraft((prev) => ({ ...prev, routeObjective: obj }))
                          }
                          className={cn(
                            'inline-flex h-8 items-center justify-center rounded-lg text-xs font-semibold whitespace-nowrap cursor-pointer',
                            active
                              ? 'bg-surface text-route shadow-xs'
                              : 'text-ink-secondary hover:text-ink-primary',
                          )}
                        >
                          <span>{ROUTE_OBJECTIVE_LABELS[obj]}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-2.5">
                  <label className="space-y-1">
                    <span className="ev-caption font-semibold text-ink-secondary block">
                      Dung lượng pin (kWh)
                    </span>
                    <input
                      type="number"
                      step="0.1"
                      min={0.5}
                      max={250}
                      value={effectiveDraft.batteryCapacityKwh}
                      onChange={(event) =>
                        handleManualFieldUpdate({
                          batteryCapacityKwh: Number(event.target.value),
                        })
                      }
                      className="h-9 w-full rounded-xl border border-border bg-canvas px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none"
                    />
                  </label>

                  <label className="space-y-1">
                    <span className="ev-caption font-semibold text-ink-secondary block">
                      Tiêu thụ (kWh/100km)
                    </span>
                    <input
                      type="number"
                      step="0.1"
                      min={0.5}
                      max={100}
                      value={effectiveDraft.consumptionKwhPer100Km}
                      onChange={(event) =>
                        handleManualFieldUpdate({
                          consumptionKwhPer100Km: Number(event.target.value),
                        })
                      }
                      className="h-9 w-full rounded-xl border border-border bg-canvas px-2.5 text-[13.5px] font-semibold text-ink-primary tabular-nums focus:border-brand focus:outline-none"
                    />
                  </label>
                </div>

                <Select
                  label="Cổng sạc ưa thích"
                  size="sm"
                  options={connectorOptions}
                  value={effectiveDraft.preferredConnectorCode}
                  onValueChange={(nextValue) =>
                    handleManualFieldUpdate({ preferredConnectorCode: nextValue })
                  }
                  className="bg-canvas"
                />

                <div className="space-y-1.5">
                  <span className="ev-caption font-semibold text-ink-secondary block">
                    Hành lang tìm trạm dọc tuyến
                  </span>
                  <div className="grid grid-cols-4 gap-1.5">
                    {CORRIDOR_BUFFER_OPTIONS.map((meters) => {
                      const active = effectiveDraft.corridorBufferMeters === meters;

                      return (
                        <button
                          key={meters}
                          type="button"
                          onClick={() =>
                            setTripPlannerDraft((prev) => ({
                              ...prev,
                              corridorBufferMeters: meters,
                            }))
                          }
                          className={cn(
                            'h-8 rounded-lg border text-xs font-semibold tabular-nums whitespace-nowrap cursor-pointer',
                            active
                              ? 'border-brand bg-brand-soft text-brand'
                              : 'border-border bg-canvas text-ink-secondary hover:border-border-strong',
                          )}
                        >
                          {formatDistance(meters)}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="flex items-center justify-between gap-2">
                  <span className="ev-caption font-semibold text-ink-secondary">
                    Số trạm dừng tối đa
                  </span>
                  <div className="flex items-center gap-1">
                    {MAX_STOPS_OPTIONS.map((stops) => {
                      const active = effectiveDraft.maxStops === stops;

                      return (
                        <button
                          key={stops}
                          type="button"
                          onClick={() =>
                            setTripPlannerDraft((prev) => ({ ...prev, maxStops: stops }))
                          }
                          className={cn(
                            'h-7 w-8 rounded-lg border text-xs font-semibold tabular-nums cursor-pointer',
                            active
                              ? 'border-brand bg-brand-soft text-brand'
                              : 'border-border bg-canvas text-ink-secondary',
                          )}
                        >
                          {stops}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <label className="flex items-center gap-2 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={effectiveDraft.openNow}
                    onChange={(event) =>
                      setTripPlannerDraft((prev) => ({
                        ...prev,
                        openNow: event.target.checked,
                        rankingPreset: prev.rankingPreset || RankingPriorityPreset.BALANCED,
                      }))
                    }
                    className="h-4 w-4 accent-brand rounded"
                  />
                  <span className="ev-caption font-medium text-ink-primary">
                    Chỉ ưu tiên trạm đang mở cửa
                  </span>
                </label>
              </div>
            )}
          </div>

          {validationError && (
            <div
              role="alert"
              className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3 py-2 text-xs font-medium text-status-danger"
            >
              {validationError}
            </div>
          )}

          <Button
            type="button"
            fullWidth
            size="md"
            isLoading={planTripMutation.isPending}
            disabled={!routingOrigin || !routingDestination}
            leftIcon={<BatteryCharging className="h-4 w-4" />}
            onClick={() => void runTripPlan()}
          >
            Lập kế hoạch hành trình
          </Button>
        </div>
      )}

      {/* Xử lý riêng lỗi 422 UNREACHABLE_WITH_BATTERY */}
      {isUnreachableBatteryError && (
        <div
          role="alert"
          className="rounded-2xl border border-status-warn/35 bg-status-warn-bg/60 p-3.5 space-y-2.5"
        >
          <div className="flex items-start gap-2.5">
            <AlertTriangle
              className="h-5 w-5 shrink-0 text-status-warn mt-0.5"
              aria-hidden="true"
            />
            <div className="min-w-0 space-y-1">
              <p className="ev-title-card text-ink-primary">
                Không đủ pin tới đích với cấu hình hiện tại
              </p>
              <p className="ev-meta">
                {isApiProblemError(planTripMutation.error)
                  ? planTripMutation.error.detail
                  : 'Không tìm thấy trạm sạc phù hợp trong tầm pin và hành lang đã chọn.'}
              </p>
            </div>
          </div>

          <div className="flex flex-wrap gap-1.5">
            {effectiveDraft.corridorBufferMeters < 6_000 && (
              <Button
                type="button"
                size="sm"
                variant="secondary"
                onClick={() => void runTripPlan({ corridorBufferMeters: 6_000 })}
              >
                Mở hành lang 6 km
              </Button>
            )}
            {effectiveDraft.currentSocPercent < 60 && (
              <Button
                type="button"
                size="sm"
                variant="secondary"
                onClick={() => void runTripPlan({ currentSocPercent: 60 })}
              >
                Thử với 60% pin
              </Button>
            )}
            <Button
              type="button"
              size="sm"
              variant="ghost"
              onClick={() => {
                setIsFormOpen(true);
                setIsAdvancedOpen(true);
              }}
            >
              Chỉnh thông số
            </Button>
          </div>
        </div>
      )}

      {planTripMutation.isError && !isUnreachableBatteryError && (
        <ErrorBanner
          error={planTripMutation.error}
          onRetry={() => {
            void runTripPlan();
          }}
        />
      )}

      {/* Kết quả lập hành trình theo pin */}
      {tripPlanResult && (
        <div className="space-y-3">
          <div
            className={cn(
              'rounded-2xl border px-3.5 py-2.5 flex items-start gap-2.5',
              tripPlanResult.feasible === false
                ? 'border-status-danger/35 bg-status-danger-bg/60'
                : tripPlanResult.chargingRequired
                  ? 'border-route/25 bg-route-soft/45'
                  : 'border-brand/25 bg-brand-soft/45',
            )}
          >
            {tripPlanResult.feasible === false ? (
              <AlertTriangle
                className="h-4.5 w-4.5 shrink-0 text-status-danger mt-0.5"
                aria-hidden="true"
              />
            ) : tripPlanResult.chargingRequired ? (
              <Zap className="h-4.5 w-4.5 shrink-0 text-route mt-0.5" aria-hidden="true" />
            ) : (
              <CheckCircle2
                className="h-4.5 w-4.5 shrink-0 text-brand mt-0.5"
                aria-hidden="true"
              />
            )}
            <div className="min-w-0">
              <p
                className={cn(
                  'ev-title-card',
                  tripPlanResult.feasible === false && 'text-status-danger',
                )}
              >
                {tripPlanResult.feasible === false
                  ? 'Cảnh báo: Không đủ pin cho tuyến qua trạm đã chọn'
                  : tripPlanResult.chargingRequired
                    ? `Cần dừng sạc ${tripPlanResult.chargingStops.length} lần dọc đường`
                    : 'Đủ pin đi thẳng — Không cần dừng sạc'}
              </p>
              {tripPlanResult.feasible === false && tripPlanResult.infeasibilityReason ? (
                <p className="mt-0.5 text-xs leading-relaxed text-status-danger/90">
                  {tripPlanResult.infeasibilityReason}
                </p>
              ) : (
                <p className="ev-caption mt-0.5 tabular-nums">
                  Xuất phát {formatSocPercent(tripPlanResult.startingSocPercent)} → Tới đích còn{' '}
                  <strong className="text-ink-primary">
                    {formatSocPercent(tripPlanResult.estimatedFinalArrivalSocPercent)}
                  </strong>
                </p>
              )}
            </div>
          </div>

          {/* Tóm tắt 4 chỉ số hành trình */}
          <div className="grid grid-cols-2 gap-2">
            <div className="rounded-xl border border-border bg-canvas px-3 py-2">
              <p className="ev-caption">Quãng đường</p>
              <p className="ev-metric text-ink-primary mt-0.5">
                {formatDistance(tripPlanResult.totalDistanceMeters)}
              </p>
            </div>

            <div className="rounded-xl border border-border bg-canvas px-3 py-2">
              <p className="ev-caption">Tổng thời gian</p>
              <p className="ev-metric text-route mt-0.5">
                {formatDuration(tripPlanResult.totalTripSeconds)}
              </p>
              {tripPlanResult.totalChargingSeconds > 0 && (
                <p className="ev-caption tabular-nums">
                  Lái {formatDuration(tripPlanResult.totalDrivingSeconds)} · Sạc{' '}
                  {formatDuration(tripPlanResult.totalChargingSeconds)}
                </p>
              )}
            </div>

            <div className="rounded-xl border border-border bg-canvas px-3 py-2">
              <p className="ev-caption">Điện năng dự kiến</p>
              <p className="ev-metric text-ink-primary mt-0.5">
                {formatEnergyKwh(tripPlanResult.estimatedTotalEnergyKwh)}
              </p>
            </div>

            <div className="rounded-xl border border-border bg-canvas px-3 py-2">
              <p className="ev-caption">Pin khi tới đích</p>
              <p className="ev-metric text-brand mt-0.5">
                {formatSocPercent(tripPlanResult.estimatedFinalArrivalSocPercent)}
              </p>
            </div>
          </div>

          {/* Timeline chặng đi & trạm dừng sạc */}
          <div className="space-y-2.5">
            <p className="ev-label">Lộ trình & Mức pin từng chặng</p>

            <div className="space-y-2">
              {tripPlanResult.legs.map((leg, index) => {
                const matchingStop = tripPlanResult.chargingStops[index] ?? null;

                return (
                  <Fragment key={`trip-timeline-leg-${leg.legIndex}`}>
                    <div className="rounded-xl border border-border bg-surface p-3 space-y-2">
                      <div className="flex items-start justify-between gap-2">
                        <div className="min-w-0">
                          <div className="flex items-center gap-1.5">
                            <Badge tone="route" size="sm">
                              Chặng {leg.legIndex}
                            </Badge>
                            <span className="ev-caption tabular-nums">
                              {formatDistance(leg.distanceMeters)} ·{' '}
                              {formatDuration(leg.durationSeconds)}
                            </span>
                          </div>
                          <p className="ev-meta font-medium text-ink-primary mt-1 line-clamp-2">
                            {leg.fromLabel} → {leg.toLabel}
                          </p>
                        </div>

                        <span className="shrink-0 ev-caption font-semibold text-ink-secondary tabular-nums whitespace-nowrap">
                          -{formatEnergyKwh(leg.energyConsumedKwh)}
                        </span>
                      </div>

                      <SocProgressBar
                        socPercent={leg.arrivalSocPercent}
                        label={`Pin: ${formatSocPercent(leg.departureSocPercent)} → ${formatSocPercent(leg.arrivalSocPercent)}`}
                      />
                    </div>

                    {matchingStop && (
                      <div className="rounded-xl border border-brand/35 bg-brand-soft/25 p-3 space-y-2.5">
                        <div className="flex items-start justify-between gap-2">
                          <div className="flex items-start gap-2 min-w-0">
                            <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-brand text-[11px] font-bold text-surface">
                              {matchingStop.stopOrder}
                            </span>
                            <div className="min-w-0">
                              <p className="ev-title-card truncate">
                                {matchingStop.station.name}
                              </p>
                              <p className="ev-caption truncate mt-0.5">
                                {matchingStop.station.address}
                              </p>
                            </div>
                          </div>

                          <Badge tone="brand" size="sm">
                            <Zap className="h-3 w-3" aria-hidden="true" />
                            {formatPowerKw(matchingStop.estimatedChargePowerKw)}
                          </Badge>
                        </div>

                        <SocProgressBar
                          socPercent={matchingStop.arrivalSocPercent}
                          targetSocPercent={matchingStop.targetSocPercent}
                          label="Nạp pin tại trạm"
                        />

                        <div className="flex flex-wrap items-center gap-x-3 gap-y-1 ev-caption tabular-nums">
                          <span className="inline-flex items-center gap-1 font-semibold text-brand">
                            <Clock className="h-3 w-3" aria-hidden="true" />
                            Sạc ~{formatDuration(matchingStop.estimatedChargingSeconds)}
                          </span>
                          <span>+{formatEnergyKwh(matchingStop.energyAddedKwh)}</span>
                          {matchingStop.detourDistanceMeters > 0 && (
                            <span className="inline-flex items-center gap-1">
                              <Route className="h-3 w-3" aria-hidden="true" />
                              Lệch tuyến {formatDistance(matchingStop.detourDistanceMeters)}
                            </span>
                          )}
                        </div>

                        {matchingStop.scoreBreakdown.length > 0 && (
                          <div>
                            <button
                              type="button"
                              onClick={() =>
                                setExpandedStopOrder((prev) =>
                                  prev === matchingStop.stopOrder ? null : matchingStop.stopOrder,
                                )
                              }
                              className="inline-flex items-center gap-1 text-[11px] font-semibold text-ink-secondary hover:text-brand cursor-pointer"
                            >
                              <span>
                                {expandedStopOrder === matchingStop.stopOrder
                                  ? 'Ẩn điểm đánh giá trạm'
                                  : 'Xem điểm đánh giá trạm'}
                              </span>
                              {expandedStopOrder === matchingStop.stopOrder ? (
                                <ChevronUp className="h-3.5 w-3.5" aria-hidden="true" />
                              ) : (
                                <ChevronDown className="h-3.5 w-3.5" aria-hidden="true" />
                              )}
                            </button>

                            {expandedStopOrder === matchingStop.stopOrder && (
                              <div className="mt-2">
                                <ScoreBreakdownPanel breakdown={matchingStop.scoreBreakdown} />
                              </div>
                            )}
                          </div>
                        )}

                        <div className="flex items-center gap-2 pt-1 border-t border-brand/15">
                          <button
                            type="button"
                            onClick={() => handleFocusStopOnMap(matchingStop)}
                            className="inline-flex h-8 flex-1 items-center justify-center gap-1 rounded-lg border border-border bg-surface px-2.5 text-xs font-semibold text-ink-primary hover:bg-surface-subtle whitespace-nowrap cursor-pointer"
                          >
                            <MapPin className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
                            <span>Xem trên bản đồ</span>
                          </button>

                          <button
                            type="button"
                            onClick={() =>
                              navigate(buildStationDetailPath(matchingStop.station.stationId))
                            }
                            className="inline-flex h-8 flex-1 items-center justify-center gap-1 rounded-lg bg-brand px-2.5 text-xs font-semibold text-surface hover:bg-brand-hover whitespace-nowrap cursor-pointer"
                          >
                            <span>Chi tiết trạm</span>
                            <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                          </button>
                        </div>
                      </div>
                    )}
                  </Fragment>
                );
              })}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

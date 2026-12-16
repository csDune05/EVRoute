import { useQueryClient } from '@tanstack/react-query';
import { useCallback } from 'react';

import type { MapActionResponse } from '@/features/assistant/types/assistant.types';
import {
  extractBestStationResult,
  extractEvTripPlanResult,
  extractGeoPoint,
  extractHighlightStationsPayload,
  extractNumber,
  extractPointToPointResult,
  extractString,
  parsePriorityPreset,
  parseRouteObjective,
  parseStationFilterPatch,
  parseVehicleProfile,
} from '@/features/assistant/utils/mapActionHelpers';
import { useRoutingSession } from '@/features/routing';
import { EMPTY_STATION_FILTERS } from '@/features/stations';
import type { StationFilterState } from '@/features/stations';
import { useToast } from '@/shared/hooks/toastContext';
import { nextRouteFitVersion, useMapState } from '@/shared/map';

export interface UseMapActionDispatcherOptions {
  onApplyStationFilters?: (filters: StationFilterState) => void;
}

export function useMapActionDispatcher(options: UseMapActionDispatcherOptions = {}) {
  const { onApplyStationFilters } = options;
  const queryClient = useQueryClient();
  const { pushToast } = useToast();
  const {
    setSelectedStationId,
    setIsNearbySheetOpen,
    setRoutingOrigin,
    setRoutingDestination,
    setRouteOverlay,
    setSelectedRankedStationId,
    setAiHighlight,
    clearAiHighlight,
    openRoutingWorkspace,
    exitRoutingMode,
    flyToPoint,
  } = useMapState();
  const {
    setPointToPointDraft,
    setBestStationDraft,
    setBestStationResult,
    setTripPlannerDraft,
    setTripPlanResult,
  } = useRoutingSession();

  const dispatchAction = useCallback(
    (action: MapActionResponse, silent = false): boolean => {
      const payload = action.payload ?? {};

      switch (action.type) {
        case 'FOCUS_STATION': {
          const stationId = extractString(payload.stationId);
          const location = extractGeoPoint(payload.location);
          if (!stationId) {
            return false;
          }

          setSelectedStationId(stationId);
          setIsNearbySheetOpen(false);
          if (location) {
            flyToPoint(location, { zoom: 16, offsetY: 60 });
          }
          if (!silent) {
            pushToast({ title: action.label || 'Đã định vị trạm sạc trên bản đồ', tone: 'ok' });
          }

          return true;
        }

        case 'HIGHLIGHT_STATIONS': {
          const parsed = extractHighlightStationsPayload(payload);
          if (!parsed) {
            return false;
          }

          if (parsed.reason !== 'CORRIDOR_STATIONS') {
            exitRoutingMode();
          }

          setSelectedStationId(null);
          setIsNearbySheetOpen(false);
          setAiHighlight({
            reason: parsed.reason,
            title: parsed.title,
            stations: parsed.stations,
            filterOnly: parsed.filterOnlyDefault,
            fitVersion: nextRouteFitVersion(),
          });

          if (!silent) {
            pushToast({
              title: action.label || `Đã làm nổi bật ${parsed.stations.length} trạm sạc trên bản đồ`,
              tone: 'ok',
            });
          }

          return true;
        }

        case 'APPLY_STATION_FILTERS': {
          const patch = parseStationFilterPatch(payload.filters);
          const focusPoint = extractGeoPoint(payload.focusPoint);

          exitRoutingMode();
          if (onApplyStationFilters) {
            onApplyStationFilters({
              ...EMPTY_STATION_FILTERS,
              ...patch,
            });
          }
          if (focusPoint) {
            flyToPoint(focusPoint, { zoom: 14 });
          }
          if (!silent) {
            pushToast({ title: action.label || 'Đã cập nhật bộ lọc trên bản đồ', tone: 'ok' });
          }

          return true;
        }

        case 'SHOW_POINT_TO_POINT_ROUTE': {
          const origin = extractGeoPoint(payload.origin);
          const destination = extractGeoPoint(payload.destination);
          const routeResult = extractPointToPointResult(payload);
          if (!origin || !destination || !routeResult) {
            return false;
          }

          const vehicleProfile = parseVehicleProfile(payload.vehicleProfile);
          const objective = parseRouteObjective(payload.objective);
          const originPoint = {
            ...origin,
            label: extractString(payload.originLabel) ?? 'Điểm xuất phát',
          };
          const destinationPoint = {
            ...destination,
            label: extractString(payload.destinationLabel) ?? 'Điểm đến',
          };

          queryClient.setQueryData(
            [
              'routing',
              'point-to-point',
              originPoint.latitude,
              originPoint.longitude,
              destinationPoint.latitude,
              destinationPoint.longitude,
              vehicleProfile,
              objective,
            ],
            routeResult,
          );

          setSelectedStationId(null);
          setRoutingOrigin(originPoint);
          setRoutingDestination(destinationPoint);
          setPointToPointDraft({ vehicleProfile, objective });
          openRoutingWorkspace('point-to-point');
          setRouteOverlay({
            origin: originPoint,
            destination: destinationPoint,
            primaryLine: routeResult.geometry,
            secondaryLines: [],
            rankedMarkers: [],
            fitVersion: nextRouteFitVersion(),
          });

          if (!silent) {
            pushToast({ title: action.label || 'Đã vẽ tuyến đường trên bản đồ', tone: 'ok' });
          }

          return true;
        }

        case 'SHOW_BEST_STATIONS': {
          const origin = extractGeoPoint(payload.origin);
          const bestResult = extractBestStationResult(payload);
          if (!origin || !bestResult) {
            return false;
          }

          const vehicleProfile = parseVehicleProfile(payload.vehicleProfile);
          const routeObjective = parseRouteObjective(payload.routeObjective);
          const priorityPreset = parsePriorityPreset(payload.priorityPreset);
          const searchRadiusMeters = extractNumber(payload.searchRadiusMeters) ?? 10_000;
          const originPoint = {
            ...origin,
            label: extractString(payload.originLabel) ?? 'Điểm xuất phát',
          };
          const topStation = bestResult.recommendations[0] ?? null;

          setSelectedStationId(null);
          setRoutingOrigin(originPoint);
          setBestStationDraft((prev) => ({
            ...prev,
            vehicleProfile,
            routeObjective,
            searchRadiusMeters,
            preset: priorityPreset,
          }));
          setBestStationResult(bestResult);
          setSelectedRankedStationId(topStation?.station.stationId ?? null);
          openRoutingWorkspace('best-station');

          if (topStation) {
            const activeId = topStation.station.stationId;
            setRouteOverlay({
              origin: originPoint,
              destination: {
                ...topStation.station.location,
                label: topStation.station.name,
                stationId: activeId,
              },
              primaryLine: topStation.geometry,
              secondaryLines: bestResult.recommendations
                .filter((item) => item.station.stationId !== activeId && item.geometry)
                .map((item) => ({
                  id: item.station.stationId,
                  rank: item.rank,
                  geometry: item.geometry!,
                })),
              rankedMarkers: bestResult.recommendations.map((item) => ({
                id: item.station.stationId,
                rank: item.rank,
                name: item.station.name,
                location: item.station.location,
                isSelected: item.station.stationId === activeId,
              })),
              fitVersion: nextRouteFitVersion(),
            });
          }

          if (!silent) {
            pushToast({
              title: action.label || 'Đã hiển thị các trạm sạc tối ưu trên bản đồ',
              tone: 'ok',
            });
          }

          return true;
        }

        case 'SHOW_EV_TRIP_PLAN': {
          const origin = extractGeoPoint(payload.origin);
          const destination = extractGeoPoint(payload.destination);
          const tripResult = extractEvTripPlanResult(payload);
          if (!origin || !destination || !tripResult) {
            return false;
          }

          const vehicleProfile = parseVehicleProfile(payload.vehicleProfile);
          const routeObjective = parseRouteObjective(payload.routeObjective);
          const originPoint = {
            ...origin,
            label: extractString(payload.originLabel) ?? 'Điểm xuất phát',
          };
          const destinationPoint = {
            ...destination,
            label: extractString(payload.destinationLabel) ?? 'Điểm đến',
          };
          const rawEnergy =
            typeof payload.vehicleEnergy === 'object' && payload.vehicleEnergy !== null
              ? (payload.vehicleEnergy as Record<string, unknown>)
              : {};

          setSelectedStationId(null);
          clearAiHighlight();
          setRoutingOrigin(originPoint);
          setRoutingDestination(destinationPoint);
          setTripPlannerDraft((prev) => ({
            ...prev,
            vehicleSource: 'manual',
            vehicleProfile,
            routeObjective,
            batteryCapacityKwh: extractNumber(rawEnergy.batteryCapacityKwh) ?? prev.batteryCapacityKwh,
            currentSocPercent: extractNumber(rawEnergy.currentSocPercent) ?? prev.currentSocPercent,
            minArrivalSocPercent:
              extractNumber(rawEnergy.minArrivalSocPercent) ?? prev.minArrivalSocPercent,
            targetChargeSocPercent:
              extractNumber(rawEnergy.targetChargeSocPercent) ?? prev.targetChargeSocPercent,
            consumptionKwhPer100Km:
              extractNumber(rawEnergy.consumptionKwhPer100Km) ?? prev.consumptionKwhPer100Km,
            maxVehicleChargePowerKw:
              extractNumber(rawEnergy.maxVehicleChargePowerKw) ?? prev.maxVehicleChargePowerKw,
          }));
          setTripPlanResult(tripResult);
          openRoutingWorkspace('trip-planner');
          setRouteOverlay({
            origin: originPoint,
            destination: destinationPoint,
            primaryLine: null,
            secondaryLines: [],
            rankedMarkers: [],
            tripLegs: tripResult.legs
              .filter((leg) => Boolean(leg.geometry))
              .map((leg) => ({
                legIndex: leg.legIndex,
                geometry: leg.geometry!,
              })),
            chargingStopMarkers: tripResult.chargingStops.map((stop) => ({
              stopOrder: stop.stopOrder,
              stationId: stop.station.stationId,
              name: stop.station.name,
              location: stop.station.location,
              arrivalSocPercent: stop.arrivalSocPercent,
              targetSocPercent: stop.targetSocPercent,
              estimatedChargingSeconds: stop.estimatedChargingSeconds,
            })),
            fitVersion: nextRouteFitVersion(),
          });

          if (!silent) {
            const isInfeasible = tripResult.feasible === false;
            pushToast({
              title: isInfeasible
                ? 'Cảnh báo: Pin không đủ cho tuyến qua trạm đã chọn'
                : action.label || 'Đã đồng bộ kế hoạch hành trình lên bản đồ',
              description: isInfeasible ? (tripResult.infeasibilityReason ?? undefined) : undefined,
              tone: isInfeasible ? 'warn' : 'ok',
            });
          }

          return true;
        }

        default:
          return false;
      }
    },
    [
      clearAiHighlight,
      exitRoutingMode,
      flyToPoint,
      onApplyStationFilters,
      openRoutingWorkspace,
      pushToast,
      queryClient,
      setAiHighlight,
      setBestStationDraft,
      setBestStationResult,
      setIsNearbySheetOpen,
      setPointToPointDraft,
      setRouteOverlay,
      setRoutingDestination,
      setRoutingOrigin,
      setSelectedRankedStationId,
      setSelectedStationId,
      setTripPlanResult,
      setTripPlannerDraft,
    ],
  );

  const dispatchActions = useCallback(
    (actions: MapActionResponse[]) => {
      if (actions.length === 0) {
        return;
      }
      actions.forEach((action, index) => {
        dispatchAction(action, index < actions.length - 1);
      });
    },
    [dispatchAction],
  );

  return { dispatchAction, dispatchActions };
}

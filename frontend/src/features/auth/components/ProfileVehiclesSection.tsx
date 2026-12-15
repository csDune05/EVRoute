import { Bike, Car, Check, Pencil, Plus, Sparkles, Star, Trash2, X } from 'lucide-react';
import { useState } from 'react';
import type { FormEvent } from 'react';

import { useUserVehicles } from '@/features/auth/hooks/useUserVehicles';
import type {
  UpsertUserVehicleRequest,
  UserVehicleResponse,
} from '@/features/auth/types/auth.types';
import { getFieldErrorMap, isApiProblemError } from '@/shared/api/problemDetails';
import { Badge, Button, EmptyState, ErrorBanner, Input, Select, Skeleton } from '@/shared/components/ui';
import { VehicleProfileCode } from '@/shared/constants/evEnums';
import {
  getConnectorOptionsForProfile,
  getDefaultPresetForProfile,
  getPresetsForProfile,
  isConnectorCompatibleWithProfile,
} from '@/shared/constants/evVehiclePresets';
import type { EvVehiclePreset } from '@/shared/constants/evVehiclePresets';
import { VEHICLE_PROFILE_LABELS } from '@/shared/constants/labels';
import { cn } from '@/shared/lib/cn';

type FormMode = { kind: 'closed' } | { kind: 'create' } | { kind: 'edit'; vehicle: UserVehicleResponse };

export function ProfileVehiclesSection() {
  const {
    vehicles,
    isLoading,
    isError,
    error,
    isSaving,
    deletingId,
    settingDefaultId,
    refetch,
    createVehicle,
    updateVehicle,
    deleteVehicle,
    setDefaultVehicle,
  } = useUserVehicles();

  const [formMode, setFormMode] = useState<FormMode>({ kind: 'closed' });

  const handleSubmitForm = async (payload: UpsertUserVehicleRequest) => {
    if (formMode.kind === 'edit') {
      await updateVehicle(formMode.vehicle.id, payload);
    } else {
      await createVehicle(payload);
    }
    setFormMode({ kind: 'closed' });
  };

  if (formMode.kind !== 'closed') {
    const editingVehicle = formMode.kind === 'edit' ? formMode.vehicle : null;

    return (
      <VehicleEditorForm
        key={editingVehicle ? editingVehicle.id : 'create-vehicle'}
        initialVehicle={editingVehicle}
        isFirstVehicle={vehicles.length === 0}
        isSaving={isSaving}
        onCancel={() => setFormMode({ kind: 'closed' })}
        onSubmit={handleSubmitForm}
      />
    );
  }

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between gap-2">
        <p className="ev-meta">
          Lưu thông số xe để lập hành trình theo pin chỉ với 1 chạm.
        </p>
        <Button
          type="button"
          size="sm"
          leftIcon={<Plus className="h-3.5 w-3.5" />}
          onClick={() => setFormMode({ kind: 'create' })}
          className="shrink-0 whitespace-nowrap"
        >
          Thêm xe
        </Button>
      </div>

      {isLoading ? (
        <div className="space-y-2">
          <Skeleton className="h-20 w-full rounded-xl" />
          <Skeleton className="h-20 w-full rounded-xl" />
        </div>
      ) : isError ? (
        <ErrorBanner
          error={error}
          onRetry={() => {
            void refetch();
          }}
        />
      ) : vehicles.length === 0 ? (
        <EmptyState
          icon={<Car className="h-5 w-5 text-brand" aria-hidden="true" />}
          title="Chưa có xe điện cá nhân"
          description="Thêm mẫu xe bạn đang sử dụng để tự động điền dung lượng pin, mức tiêu thụ điện và cổng sạc ưa thích."
          action={
            <Button
              type="button"
              size="sm"
              leftIcon={<Plus className="h-4 w-4" />}
              onClick={() => setFormMode({ kind: 'create' })}
            >
              Thêm xe đầu tiên
            </Button>
          }
          className="py-6"
        />
      ) : (
        <ul className="space-y-2.5 max-h-72 overflow-y-auto pr-0.5">
          {vehicles.map((vehicle) => {
            const isCar = vehicle.vehicleProfileCode === VehicleProfileCode.CAR;
            const isDeleting = deletingId === vehicle.id;
            const isSettingDefault = settingDefaultId === vehicle.id;

            return (
              <li
                key={vehicle.id}
                className={cn(
                  'rounded-xl border bg-canvas p-3 space-y-2',
                  vehicle.isDefault ? 'border-brand/40 bg-brand-soft/20' : 'border-border',
                )}
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="flex items-start gap-2.5 min-w-0">
                    <span
                      className={cn(
                        'flex h-9 w-9 shrink-0 items-center justify-center rounded-xl',
                        isCar ? 'bg-brand-soft text-brand' : 'bg-route-soft text-route',
                      )}
                    >
                      {isCar ? (
                        <Car className="h-4 w-4" aria-hidden="true" />
                      ) : (
                        <Bike className="h-4 w-4" aria-hidden="true" />
                      )}
                    </span>

                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <p className="ev-title-card truncate">{vehicle.nickname}</p>
                        {vehicle.isDefault && (
                          <Badge tone="brand" size="sm">
                            <Star className="h-2.5 w-2.5 fill-current" aria-hidden="true" />
                            Mặc định
                          </Badge>
                        )}
                      </div>

                      <p className="ev-caption mt-0.5 tabular-nums">
                        {VEHICLE_PROFILE_LABELS[vehicle.vehicleProfileCode]} ·{' '}
                        {vehicle.batteryCapacityKwh} kWh · {vehicle.consumptionKwhPer100km}{' '}
                        kWh/100km
                        {vehicle.preferredConnectorCode ? ` · ${vehicle.preferredConnectorCode}` : ''}
                      </p>
                    </div>
                  </div>
                </div>

                <div className="flex flex-wrap items-center justify-end gap-1.5 pt-1 border-t border-border/60">
                  {!vehicle.isDefault && (
                    <button
                      type="button"
                      disabled={isSettingDefault}
                      onClick={() => void setDefaultVehicle(vehicle)}
                      className="inline-flex h-7 items-center gap-1 rounded-lg border border-border bg-surface px-2.5 text-[11px] font-semibold text-ink-secondary hover:border-brand/40 hover:text-brand cursor-pointer disabled:opacity-50"
                    >
                      <Check className="h-3 w-3" aria-hidden="true" />
                      <span>Đặt mặc định</span>
                    </button>
                  )}

                  <button
                    type="button"
                    onClick={() => setFormMode({ kind: 'edit', vehicle })}
                    className="inline-flex h-7 items-center gap-1 rounded-lg border border-border bg-surface px-2.5 text-[11px] font-semibold text-ink-secondary hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
                  >
                    <Pencil className="h-3 w-3" aria-hidden="true" />
                    <span>Sửa</span>
                  </button>

                  <button
                    type="button"
                    disabled={isDeleting}
                    onClick={() => void deleteVehicle(vehicle.id)}
                    aria-label={`Xóa xe ${vehicle.nickname}`}
                    className="inline-flex h-7 items-center gap-1 rounded-lg border border-border bg-surface px-2.5 text-[11px] font-semibold text-status-danger hover:bg-status-danger-bg cursor-pointer disabled:opacity-50"
                  >
                    <Trash2 className="h-3 w-3" aria-hidden="true" />
                    <span>Xóa</span>
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

interface VehicleEditorFormProps {
  initialVehicle: UserVehicleResponse | null;
  isFirstVehicle: boolean;
  isSaving: boolean;
  onCancel: () => void;
  onSubmit: (payload: UpsertUserVehicleRequest) => Promise<void>;
}

function VehicleEditorForm({
  initialVehicle,
  isFirstVehicle,
  isSaving,
  onCancel,
  onSubmit,
}: VehicleEditorFormProps) {
  const [nickname, setNickname] = useState(initialVehicle?.nickname ?? '');
  const [vehicleProfileCode, setVehicleProfileCode] = useState<VehicleProfileCode>(
    initialVehicle?.vehicleProfileCode ?? VehicleProfileCode.CAR,
  );
  const [batteryCapacityKwh, setBatteryCapacityKwh] = useState(
    initialVehicle ? String(initialVehicle.batteryCapacityKwh) : '41.9',
  );
  const [consumptionKwhPer100km, setConsumptionKwhPer100km] = useState(
    initialVehicle ? String(initialVehicle.consumptionKwhPer100km) : '15.5',
  );
  const [preferredConnectorCode, setPreferredConnectorCode] = useState(
    initialVehicle?.preferredConnectorCode ?? 'CCS2',
  );
  const [isDefault, setIsDefault] = useState(initialVehicle?.isDefault ?? isFirstVehicle);
  const [selectedPresetId, setSelectedPresetId] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const connectorOptions = getConnectorOptionsForProfile(vehicleProfileCode);
  const carPresets = getPresetsForProfile(VehicleProfileCode.CAR);
  const motorcyclePresets = getPresetsForProfile(VehicleProfileCode.MOTORCYCLE);
  const activePresets =
    vehicleProfileCode === VehicleProfileCode.CAR ? carPresets : motorcyclePresets;

  const handleProfileChange = (nextProfile: VehicleProfileCode) => {
    setVehicleProfileCode(nextProfile);
    setSelectedPresetId(null);
    if (!isConnectorCompatibleWithProfile(preferredConnectorCode, nextProfile)) {
      setPreferredConnectorCode(nextProfile === VehicleProfileCode.CAR ? 'CCS2' : '');
    }
    if (!initialVehicle) {
      const fallback = getDefaultPresetForProfile(nextProfile);
      setBatteryCapacityKwh(String(fallback.batteryCapacityKwh));
      setConsumptionKwhPer100km(String(fallback.consumptionKwhPer100Km));
    }
  };

  const applyPreset = (preset: EvVehiclePreset) => {
    setSelectedPresetId(preset.id);
    setNickname(preset.name);
    setVehicleProfileCode(preset.vehicleProfileCode);
    setBatteryCapacityKwh(String(preset.batteryCapacityKwh));
    setConsumptionKwhPer100km(String(preset.consumptionKwhPer100Km));
    setPreferredConnectorCode(preset.preferredConnectorCode ?? '');
    setFormError(null);
    setFieldErrors({});
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);
    setFieldErrors({});

    const trimmedName = nickname.trim();
    const battery = Number(batteryCapacityKwh);
    const consumption = Number(consumptionKwhPer100km);

    const errors: Record<string, string> = {};
    if (trimmedName.length === 0) {
      errors.nickname = 'Vui lòng nhập tên gợi nhớ cho xe.';
    }
    if (!Number.isFinite(battery) || battery <= 0 || battery > 250) {
      errors.batteryCapacityKwh = 'Dung lượng pin cần nằm trong khoảng 0,5 – 250 kWh.';
    }
    if (!Number.isFinite(consumption) || consumption <= 0 || consumption > 100) {
      errors.consumptionKwhPer100km = 'Mức tiêu thụ cần nằm trong khoảng 0,5 – 100 kWh/100km.';
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);

      return;
    }

    try {
      await onSubmit({
        nickname: trimmedName,
        vehicleProfileCode,
        batteryCapacityKwh: battery,
        consumptionKwhPer100km: consumption,
        preferredConnectorCode: preferredConnectorCode.trim() || null,
        isDefault,
      });
    } catch (error: unknown) {
      setFieldErrors(getFieldErrorMap(error));
      setFormError(
        isApiProblemError(error) ? error.detail : 'Không thể lưu thông số xe lúc này.',
      );
    }
  };

  return (
    <form onSubmit={(event) => void handleSubmit(event)} className="space-y-3">
      <div className="flex items-center justify-between gap-2">
        <h3 className="ev-title-section">
          {initialVehicle ? 'Chỉnh sửa xe cá nhân' : 'Thêm xe điện mới'}
        </h3>
        <button
          type="button"
          onClick={onCancel}
          aria-label="Đóng biểu mẫu xe"
          className="inline-flex h-8 w-8 items-center justify-center rounded-xl text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer"
        >
          <X className="h-4 w-4" aria-hidden="true" />
        </button>
      </div>

      <div className="space-y-2">
        <span className="ev-label block">Loại phương tiện</span>
        <div className="grid grid-cols-2 rounded-xl border border-border bg-surface-subtle p-1">
          {[VehicleProfileCode.CAR, VehicleProfileCode.MOTORCYCLE].map((code) => {
            const active = vehicleProfileCode === code;
            const count =
              code === VehicleProfileCode.CAR ? carPresets.length : motorcyclePresets.length;

            return (
              <button
                key={code}
                type="button"
                onClick={() => handleProfileChange(code)}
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
                  {VEHICLE_PROFILE_LABELS[code]} ({count})
                </span>
              </button>
            );
          })}
        </div>

        {!initialVehicle && (
          <div className="space-y-1.5 rounded-xl border border-border bg-canvas p-2.5">
            <p className="ev-caption flex items-center gap-1">
              <Sparkles className="h-3 w-3 text-brand shrink-0" aria-hidden="true" />
              <span>
                Chọn nhanh mẫu {VEHICLE_PROFILE_LABELS[vehicleProfileCode].toLowerCase()} để tự điền
                thông số:
              </span>
            </p>
            <div className="grid grid-cols-2 gap-1.5 max-h-40 overflow-y-auto pr-0.5">
              {activePresets.map((preset) => {
                const isPicked = selectedPresetId === preset.id;

                return (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() => applyPreset(preset)}
                    className={cn(
                      'flex flex-col items-start rounded-xl border px-2.5 py-1.5 text-left transition-all cursor-pointer',
                      isPicked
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
      </div>

      <Input
        label="Tên gợi nhớ"
        type="text"
        required
        maxLength={80}
        placeholder={
          vehicleProfileCode === VehicleProfileCode.CAR
            ? 'VD: VinFast VF 6 Plus của tôi'
            : 'VD: VinFast Evo200 của tôi'
        }
        value={nickname}
        onChange={(event) => setNickname(event.target.value)}
        error={fieldErrors.nickname}
      />

      <div className="grid grid-cols-2 gap-2.5">
        <Input
          label="Dung lượng pin (kWh)"
          type="number"
          step="0.1"
          min="0.5"
          max="250"
          required
          value={batteryCapacityKwh}
          onChange={(event) => setBatteryCapacityKwh(event.target.value)}
          error={fieldErrors.batteryCapacityKwh}
        />

        <Input
          label="Tiêu thụ (kWh/100km)"
          type="number"
          step="0.1"
          min="0.5"
          max="100"
          required
          value={consumptionKwhPer100km}
          onChange={(event) => setConsumptionKwhPer100km(event.target.value)}
          error={fieldErrors.consumptionKwhPer100km}
        />
      </div>

      <Select
        id="ev-vehicle-connector"
        label="Cổng sạc ưa thích"
        options={connectorOptions}
        value={preferredConnectorCode}
        onValueChange={setPreferredConnectorCode}
      />

      <label className="flex items-center gap-2 rounded-xl border border-border bg-canvas px-3 py-2 cursor-pointer">
        <input
          type="checkbox"
          checked={isDefault}
          onChange={(event) => setIsDefault(event.target.checked)}
          className="h-4 w-4 accent-brand rounded"
        />
        <span className="ev-meta font-medium text-ink-primary">
          Đặt làm xe mặc định khi lập hành trình theo pin
        </span>
      </label>

      {formError && (
        <div
          role="alert"
          className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
        >
          {formError}
        </div>
      )}

      <div className="flex items-center gap-2 pt-1">
        <Button type="button" variant="secondary" size="md" onClick={onCancel} className="flex-1">
          Hủy
        </Button>
        <Button type="submit" size="md" isLoading={isSaving} className="flex-1">
          {initialVehicle ? 'Lưu cập nhật' : 'Thêm xe'}
        </Button>
      </div>
    </form>
  );
}

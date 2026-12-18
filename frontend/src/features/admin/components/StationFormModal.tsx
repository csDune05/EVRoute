import { Plus, Trash2 } from 'lucide-react';
import { useMemo, useState } from 'react';
import type { FormEvent } from 'react';

import { StationImageUploadField } from '@/features/admin/components/StationImageUploadField';
import { useAdminStationMutations } from '@/features/admin/hooks/useAdminStations';
import type {
  StationServiceWriteRequest,
  StationWriteRequest,
} from '@/features/admin/types/admin.types';
import {
  mapStationDetailToWriteRequest,
  parseNullableNonNegativeInt,
  validateAvailabilityCounts,
} from '@/features/admin/utils/adminStationMapper';
import {
  useAdministrativeAreas,
  useConnectorTypes,
  useOperators,
  useStationDetail,
} from '@/features/stations';
import type {
  AdministrativeArea,
  ConnectorType,
  Operator,
  StationDetail,
} from '@/features/stations';
import { getFieldErrorMap, isApiProblemError } from '@/shared/api/problemDetails';
import { Button, ErrorBanner, Input, Modal, Select, Skeleton, Switch } from '@/shared/components/ui';
import {
  ChargingCurrentType,
  ServicePriceType,
  ServiceStatus,
  StationServiceType,
  StationStatus,
} from '@/shared/constants/evEnums';
import {
  CURRENT_TYPE_LABELS,
  PRICE_TYPE_LABELS,
  SERVICE_STATUS_LABELS,
  SERVICE_TYPE_LABELS,
  STATION_STATUS_LABELS,
} from '@/shared/constants/labels';

export interface StationFormModalProps {
  isOpen: boolean;
  editingStationId: string | null;
  onClose: () => void;
}

export function StationFormModal({ isOpen, editingStationId, onClose }: StationFormModalProps) {
  const isEditing = Boolean(editingStationId);
  const detailQuery = useStationDetail(editingStationId ?? undefined, isOpen && isEditing);
  const operatorsQuery = useOperators();
  const areasQuery = useAdministrativeAreas();
  const connectorsQuery = useConnectorTypes();

  const isLoadingRefs =
    operatorsQuery.isLoading || areasQuery.isLoading || connectorsQuery.isLoading;

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={isEditing ? 'Chỉnh sửa hồ sơ trạm sạc' : 'Thêm trạm sạc mới'}
      size="lg"
    >
      {!isOpen ? null : isLoadingRefs || (isEditing && detailQuery.isLoading) ? (
        <div className="space-y-3">
          <Skeleton className="h-11 w-full rounded-xl" />
          <Skeleton className="h-11 w-full rounded-xl" />
          <Skeleton className="h-32 w-full rounded-xl" />
        </div>
      ) : isEditing && detailQuery.isError ? (
        <ErrorBanner
          error={detailQuery.error}
          onRetry={() => {
            void detailQuery.refetch();
          }}
        />
      ) : (
        <StationFormBody
          key={editingStationId ? `${editingStationId}-${detailQuery.data?.updatedAt}` : 'create-station'}
          initialDetail={isEditing ? (detailQuery.data ?? null) : null}
          operators={operatorsQuery.data ?? []}
          areas={areasQuery.data ?? []}
          connectors={connectorsQuery.data ?? []}
          onClose={onClose}
        />
      )}
    </Modal>
  );
}

interface EditableServiceRow {
  localId: string;
  operatorId: string;
  serviceType: StationServiceType;
  status: ServiceStatus;
  connectorTypeCode: string;
  currentType: ChargingCurrentType;
  maxPowerKw: string;
  totalPortCount: string;
  operationalPortCount: string;
  availablePortCount: string;
  compatibleBatteryType: string;
  totalSlotCount: string;
  operationalSlotCount: string;
  readyBatteryCount: string;
  priceType: ServicePriceType;
  priceAmount: string;
}

interface StationFormBodyProps {
  initialDetail: StationDetail | null;
  operators: Operator[];
  areas: AdministrativeArea[];
  connectors: ConnectorType[];
  onClose: () => void;
}

function buildInitialServiceRows(
  initialDetail: StationDetail | null,
  defaultOperatorId: string,
): EditableServiceRow[] {
  if (!initialDetail || initialDetail.services.length === 0) {
    return [
      {
        localId: 'svc-1',
        operatorId: defaultOperatorId,
        serviceType: StationServiceType.CAR_CHARGING,
        status: ServiceStatus.OPERATIONAL,
        connectorTypeCode: 'CCS2',
        currentType: ChargingCurrentType.DC,
        maxPowerKw: '60',
        totalPortCount: '4',
        operationalPortCount: '4',
        availablePortCount: '4',
        compatibleBatteryType: '',
        totalSlotCount: '',
        operationalSlotCount: '',
        readyBatteryCount: '',
        priceType: ServicePriceType.PER_KWH,
        priceAmount: '3858',
      },
    ];
  }

  return initialDetail.services.map((service, index) => {
    const firstCharging = service.chargingCapabilities[0] ?? null;
    const firstSwap = service.swapCapabilities[0] ?? null;
    const firstPrice = service.prices[0] ?? null;

    return {
      localId: service.id || `svc-${index + 1}`,
      operatorId: service.operator.id,
      serviceType: service.serviceType,
      status: service.status,
      connectorTypeCode: firstCharging?.connectorType?.code ?? '',
      currentType: firstCharging?.currentType ?? ChargingCurrentType.UNKNOWN,
      maxPowerKw: firstCharging?.maxPowerKw !== null && firstCharging?.maxPowerKw !== undefined
        ? String(firstCharging.maxPowerKw)
        : '',
      totalPortCount:
        firstCharging?.totalPortCount !== null && firstCharging?.totalPortCount !== undefined
          ? String(firstCharging.totalPortCount)
          : '',
      operationalPortCount:
        firstCharging?.operationalPortCount !== null &&
        firstCharging?.operationalPortCount !== undefined
          ? String(firstCharging.operationalPortCount)
          : '',
      availablePortCount:
        firstCharging?.availablePortCount !== null &&
        firstCharging?.availablePortCount !== undefined
          ? String(firstCharging.availablePortCount)
          : '',
      compatibleBatteryType: firstSwap?.compatibleBatteryType ?? '',
      totalSlotCount:
        firstSwap?.totalSlotCount !== null && firstSwap?.totalSlotCount !== undefined
          ? String(firstSwap.totalSlotCount)
          : '',
      operationalSlotCount:
        firstSwap?.operationalSlotCount !== null && firstSwap?.operationalSlotCount !== undefined
          ? String(firstSwap.operationalSlotCount)
          : '',
      readyBatteryCount:
        firstSwap?.readyBatteryCount !== null && firstSwap?.readyBatteryCount !== undefined
          ? String(firstSwap.readyBatteryCount)
          : '',
      priceType:
        firstPrice?.priceType ??
        (service.serviceType === StationServiceType.BATTERY_SWAP
          ? ServicePriceType.PER_SWAP
          : ServicePriceType.PER_KWH),
      priceAmount:
        firstPrice?.money.amount !== undefined ? String(firstPrice.money.amount) : '',
    };
  });
}

function StationFormBody({
  initialDetail,
  operators,
  areas,
  connectors,
  onClose,
}: StationFormBodyProps) {
  const { createMutation, updateMutation, uploadImageMutation, deleteImageMutation } =
    useAdminStationMutations();
  const baseWriteTemplate = useMemo(
    () => (initialDetail ? mapStationDetailToWriteRequest(initialDetail) : null),
    [initialDetail],
  );
  const defaultOperatorId = operators[0]?.id ?? '';

  const [name, setName] = useState(initialDetail?.name ?? '');
  const [address, setAddress] = useState(initialDetail?.address ?? '');
  const [status, setStatus] = useState<StationStatus>(
    initialDetail?.status ?? StationStatus.ACTIVE,
  );
  const [bookable, setBookable] = useState<boolean>(Boolean(initialDetail?.bookable));
  const [administrativeAreaId, setAdministrativeAreaId] = useState(
    initialDetail?.administrativeArea ? String(initialDetail.administrativeArea.id) : '',
  );
  const [latitude, setLatitude] = useState(
    initialDetail?.location ? String(initialDetail.location.latitude) : '21.028511',
  );
  const [longitude, setLongitude] = useState(
    initialDetail?.location ? String(initialDetail.location.longitude) : '105.854165',
  );
  const [phoneNumber, setPhoneNumber] = useState(initialDetail?.phoneNumber ?? '');
  const [pendingImageFile, setPendingImageFile] = useState<File | null>(null);
  const [removeExistingImage, setRemoveExistingImage] = useState(false);
  const [services, setServices] = useState<EditableServiceRow[]>(() =>
    buildInitialServiceRows(initialDetail, defaultOperatorId),
  );
  const [formError, setFormError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const statusOptions = useMemo(
    () => [
      { value: StationStatus.ACTIVE, label: STATION_STATUS_LABELS.ACTIVE },
      { value: StationStatus.MAINTENANCE, label: STATION_STATUS_LABELS.MAINTENANCE },
      { value: StationStatus.TEMPORARILY_CLOSED, label: STATION_STATUS_LABELS.TEMPORARILY_CLOSED },
      { value: StationStatus.INACTIVE, label: STATION_STATUS_LABELS.INACTIVE },
      { value: StationStatus.UNKNOWN, label: STATION_STATUS_LABELS.UNKNOWN },
    ],
    [],
  );

  const areaOptions = useMemo(
    () => [
      { value: '', label: 'Chưa chọn khu vực hành chính' },
      ...areas.map((area) => ({ value: String(area.id), label: area.name })),
    ],
    [areas],
  );

  const operatorOptions = useMemo(
    () => operators.map((op) => ({ value: op.id, label: op.name })),
    [operators],
  );

  const connectorOptions = useMemo(
    () => [
      { value: '', label: 'Chưa rõ đầu nối' },
      ...connectors.map((c) => ({ value: c.code, label: `${c.code} · ${c.displayName}` })),
    ],
    [connectors],
  );

  const serviceTypeOptions = useMemo(
    () => [
      { value: StationServiceType.CAR_CHARGING, label: SERVICE_TYPE_LABELS.CAR_CHARGING },
      {
        value: StationServiceType.MOTORBIKE_CHARGING,
        label: SERVICE_TYPE_LABELS.MOTORBIKE_CHARGING,
      },
      { value: StationServiceType.BATTERY_SWAP, label: SERVICE_TYPE_LABELS.BATTERY_SWAP },
    ],
    [],
  );

  const serviceStatusOptions = useMemo(
    () => [
      { value: ServiceStatus.OPERATIONAL, label: SERVICE_STATUS_LABELS.OPERATIONAL },
      { value: ServiceStatus.DEGRADED, label: SERVICE_STATUS_LABELS.DEGRADED },
      { value: ServiceStatus.MAINTENANCE, label: SERVICE_STATUS_LABELS.MAINTENANCE },
      { value: ServiceStatus.OUT_OF_SERVICE, label: SERVICE_STATUS_LABELS.OUT_OF_SERVICE },
    ],
    [],
  );

  const currentTypeOptions = useMemo(
    () => [
      { value: ChargingCurrentType.DC, label: CURRENT_TYPE_LABELS.DC },
      { value: ChargingCurrentType.AC, label: CURRENT_TYPE_LABELS.AC },
      { value: ChargingCurrentType.UNKNOWN, label: CURRENT_TYPE_LABELS.UNKNOWN },
    ],
    [],
  );

  const priceTypeOptions = useMemo(
    () => [
      { value: ServicePriceType.PER_KWH, label: `Theo kWh (${PRICE_TYPE_LABELS.PER_KWH})` },
      { value: ServicePriceType.PER_SWAP, label: `Theo lượt đổi (${PRICE_TYPE_LABELS.PER_SWAP})` },
      { value: ServicePriceType.PER_SESSION, label: `Theo phiên (${PRICE_TYPE_LABELS.PER_SESSION})` },
      { value: ServicePriceType.PER_MINUTE, label: `Theo phút (${PRICE_TYPE_LABELS.PER_MINUTE})` },
    ],
    [],
  );

  const updateServiceRow = (index: number, patch: Partial<EditableServiceRow>) => {
    setServices((prev) =>
      prev.map((row, idx) => (idx === index ? { ...row, ...patch } : row)),
    );
  };

  const addServiceRow = () => {
    setServices((prev) => [
      ...prev,
      {
        localId: `svc-${Date.now()}`,
        operatorId: defaultOperatorId,
        serviceType: StationServiceType.MOTORBIKE_CHARGING,
        status: ServiceStatus.OPERATIONAL,
        connectorTypeCode: '',
        currentType: ChargingCurrentType.AC,
        maxPowerKw: '',
        totalPortCount: '4',
        operationalPortCount: '4',
        availablePortCount: '4',
        compatibleBatteryType: '',
        totalSlotCount: '',
        operationalSlotCount: '',
        readyBatteryCount: '',
        priceType: ServicePriceType.PER_KWH,
        priceAmount: '',
      },
    ]);
  };

  const removeServiceRow = (index: number) => {
    setServices((prev) => prev.filter((_, idx) => idx !== index));
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError(null);
    setFieldErrors({});

    const trimmedName = name.trim();
    const trimmedAddress = address.trim();
    const errors: Record<string, string> = {};

    if (trimmedName.length < 2) {
      errors.name = 'Tên trạm cần tối thiểu 2 ký tự.';
    }
    if (trimmedAddress.length < 5) {
      errors.address = 'Địa chỉ cần tối thiểu 5 ký tự.';
    }

    const hasLat = latitude.trim() !== '';
    const hasLon = longitude.trim() !== '';
    const parsedLat = hasLat ? Number(latitude) : null;
    const parsedLon = hasLon ? Number(longitude) : null;

    if (status === StationStatus.ACTIVE && (parsedLat === null || parsedLon === null)) {
      errors.location = 'Trạm ở trạng thái Đang hoạt động bắt buộc phải có tọa độ hợp lệ.';
    }
    if (
      (parsedLat !== null && (!Number.isFinite(parsedLat) || parsedLat < -90 || parsedLat > 90)) ||
      (parsedLon !== null && (!Number.isFinite(parsedLon) || parsedLon < -180 || parsedLon > 180))
    ) {
      errors.location = 'Tọa độ vĩ độ/kinh độ WGS84 chưa hợp lệ.';
    }

    if (services.length === 0) {
      setFormError('Trạm cần có tối thiểu 1 dịch vụ sạc hoặc đổi pin.');

      return;
    }

    const pairKeys = new Set<string>();
    const servicesPayload: StationServiceWriteRequest[] = [];

    for (let i = 0; i < services.length; i += 1) {
      const row = services[i];
      if (!row.operatorId) {
        setFormError(`Dịch vụ #${i + 1}: vui lòng chọn nhà vận hành.`);

        return;
      }

      const pairKey = `${row.operatorId}::${row.serviceType}`;
      if (pairKeys.has(pairKey)) {
        setFormError(
          `Không được trùng cặp (Nhà vận hành, Loại dịch vụ) trong cùng một trạm (Dịch vụ #${i + 1}).`,
        );

        return;
      }
      pairKeys.add(pairKey);

      const originalService = baseWriteTemplate?.services[i] ?? null;
      const isSwap = row.serviceType === StationServiceType.BATTERY_SWAP;

      let chargingCapabilities = originalService?.chargingCapabilities ?? [];
      let swapCapabilities = originalService?.swapCapabilities ?? [];

      if (isSwap) {
        const totalSlot = parseNullableNonNegativeInt(row.totalSlotCount);
        const opSlot = parseNullableNonNegativeInt(row.operationalSlotCount);
        const ready = parseNullableNonNegativeInt(row.readyBatteryCount);
        const countErr = validateAvailabilityCounts(ready, opSlot, totalSlot);
        if (countErr) {
          setFormError(`Dịch vụ #${i + 1}: ${countErr}`);

          return;
        }

        const primarySwap = {
          ...(originalService?.swapCapabilities?.[0] ?? {}),
          compatibleBatteryType: row.compatibleBatteryType.trim() || null,
          totalSlotCount: totalSlot,
          operationalSlotCount: opSlot,
          readyBatteryCount: ready,
        };
        swapCapabilities = [primarySwap, ...(originalService?.swapCapabilities?.slice(1) ?? [])];
        chargingCapabilities = [];
      } else {
        const totalPort = parseNullableNonNegativeInt(row.totalPortCount);
        const opPort = parseNullableNonNegativeInt(row.operationalPortCount);
        const availPort = parseNullableNonNegativeInt(row.availablePortCount);
        const countErr = validateAvailabilityCounts(availPort, opPort, totalPort);
        if (countErr) {
          setFormError(`Dịch vụ #${i + 1}: ${countErr}`);

          return;
        }

        const parsedPower = row.maxPowerKw.trim() ? Number(row.maxPowerKw) : null;
        if (parsedPower !== null && (!Number.isFinite(parsedPower) || parsedPower <= 0)) {
          setFormError(`Dịch vụ #${i + 1}: công suất tối đa phải lớn hơn 0.`);

          return;
        }

        const primaryCharging = {
          ...(originalService?.chargingCapabilities?.[0] ?? {}),
          connectorTypeCode: row.connectorTypeCode || null,
          currentType: row.currentType,
          maxPowerKw: parsedPower,
          totalPortCount: totalPort,
          operationalPortCount: opPort,
          availablePortCount: availPort,
        };
        chargingCapabilities = [
          primaryCharging,
          ...(originalService?.chargingCapabilities?.slice(1) ?? []),
        ];
        swapCapabilities = [];
      }

      const parsedPriceAmount = row.priceAmount.trim() ? Number(row.priceAmount) : null;
      if (parsedPriceAmount !== null && (!Number.isFinite(parsedPriceAmount) || parsedPriceAmount < 0)) {
        setFormError(`Dịch vụ #${i + 1}: mức giá tham khảo không hợp lệ.`);

        return;
      }

      const prices =
        parsedPriceAmount !== null
          ? [
              {
                ...(originalService?.prices?.[0] ?? {}),
                priceType: row.priceType,
                amount: parsedPriceAmount,
                currency: 'VND',
              },
              ...(originalService?.prices?.slice(1) ?? []),
            ]
          : (originalService?.prices?.slice(1) ?? []);

      servicesPayload.push({
        operatorId: row.operatorId,
        serviceType: row.serviceType,
        status: row.status,
        chargingCapabilities,
        swapCapabilities,
        prices,
      });
    }

    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);

      return;
    }

    const payload: StationWriteRequest = {
      name: trimmedName,
      address: trimmedAddress,
      location:
        parsedLat !== null && parsedLon !== null
          ? { latitude: parsedLat, longitude: parsedLon }
          : null,
      administrativeAreaId: administrativeAreaId ? Number(administrativeAreaId) : null,
      timezone: baseWriteTemplate?.timezone ?? 'Asia/Ho_Chi_Minh',
      phoneNumber: phoneNumber.trim() || null,
      imageUrl: initialDetail?.imageUrl ?? null,
      status,
      bookable,
      openingHours: baseWriteTemplate?.openingHours ?? [],
      services: servicesPayload,
    };

    try {
      const savedStation = initialDetail
        ? await updateMutation.mutateAsync({ stationId: initialDetail.id, payload })
        : await createMutation.mutateAsync(payload);

      if (pendingImageFile) {
        try {
          await uploadImageMutation.mutateAsync({
            stationId: savedStation.id,
            file: pendingImageFile,
          });
        } catch {
          // Station profile was already saved; uploadImageMutation displays a clear warning toast.
        }
      } else if (removeExistingImage && initialDetail?.imageUrl) {
        try {
          await deleteImageMutation.mutateAsync(savedStation.id);
        } catch {
          // Station profile was already saved; deleteImageMutation displays a clear warning toast.
        }
      }

      onClose();
    } catch (error: unknown) {
      setFieldErrors(getFieldErrorMap(error));
      setFormError(
        isApiProblemError(error) ? error.detail : 'Không thể lưu hồ sơ trạm sạc lúc này.',
      );
    }
  };

  const isSaving =
    createMutation.isPending ||
    updateMutation.isPending ||
    uploadImageMutation.isPending ||
    deleteImageMutation.isPending;

  return (
    <form onSubmit={(event) => void handleSubmit(event)} className="space-y-4">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <Input
          label="Tên trạm sạc"
          required
          minLength={2}
          maxLength={255}
          placeholder="VD: Trạm sạc nhanh VinFast Mỹ Đình"
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={fieldErrors.name}
          containerClassName="sm:col-span-2"
        />

        <Input
          label="Địa chỉ chi tiết"
          required
          minLength={5}
          maxLength={500}
          placeholder="VD: Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội"
          value={address}
          onChange={(event) => setAddress(event.target.value)}
          error={fieldErrors.address}
          containerClassName="sm:col-span-2"
        />

        <Select
          label="Trạng thái trạm"
          size="sm"
          options={statusOptions}
          value={status}
          onValueChange={(next) => setStatus(next as StationStatus)}
        />

        <Select
          label="Khu vực hành chính"
          size="sm"
          options={areaOptions}
          value={administrativeAreaId}
          onValueChange={setAdministrativeAreaId}
        />

        <Input
          label="Vĩ độ (Latitude)"
          type="number"
          step="any"
          placeholder="21.028511"
          value={latitude}
          onChange={(event) => setLatitude(event.target.value)}
          error={fieldErrors.location}
        />

        <Input
          label="Kinh độ (Longitude)"
          type="number"
          step="any"
          placeholder="105.854165"
          value={longitude}
          onChange={(event) => setLongitude(event.target.value)}
        />

        <Input
          label="Số điện thoại hỗ trợ"
          type="tel"
          maxLength={30}
          placeholder="1900232389"
          value={phoneNumber}
          onChange={(event) => setPhoneNumber(event.target.value)}
          containerClassName="sm:col-span-2"
        />

        <div className="sm:col-span-2 rounded-xl border border-border bg-canvas px-3.5 py-2.5">
          <Switch
            checked={bookable}
            onChange={setBookable}
            label="Cho phép đặt chỗ trực tuyến"
            description="Bật để người dùng có thể đặt giữ cổng sạc trước tại trạm này (nên chỉ bật cho trạm đã có rõ số lượng cổng)."
          />
        </div>

        <StationImageUploadField
          existingImageUrl={initialDetail?.imageUrl ?? null}
          pendingFile={pendingImageFile}
          markedForDelete={removeExistingImage}
          onSelectFile={setPendingImageFile}
          onToggleDeleteExisting={setRemoveExistingImage}
          disabled={isSaving}
        />
      </div>

      {/* Danh sách dịch vụ tại trạm */}
      <div className="space-y-2.5 border-t border-border pt-3.5">
        <div className="flex items-center justify-between gap-2">
          <div>
            <p className="ev-label">Dịch vụ sạc & đổi pin ({services.length})</p>
            <p className="ev-caption">
              Mỗi cặp (Nhà vận hành, Loại dịch vụ) là duy nhất trong cùng một trạm.
            </p>
          </div>
          <Button
            type="button"
            variant="secondary"
            size="sm"
            leftIcon={<Plus className="h-3.5 w-3.5" />}
            onClick={addServiceRow}
          >
            Thêm dịch vụ
          </Button>
        </div>

        <div className="space-y-3">
          {services.map((row, idx) => {
            const isSwap = row.serviceType === StationServiceType.BATTERY_SWAP;

            return (
              <div
                key={row.localId}
                className="rounded-xl border border-border bg-canvas p-3 space-y-3"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="ev-title-card">Dịch vụ #{idx + 1}</span>
                  {services.length > 1 && (
                    <button
                      type="button"
                      onClick={() => removeServiceRow(idx)}
                      className="inline-flex h-7 items-center gap-1 rounded-lg px-2 text-xs font-semibold text-status-danger hover:bg-status-danger-bg cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Xóa</span>
                    </button>
                  )}
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                  <Select
                    label="Nhà vận hành"
                    size="sm"
                    options={operatorOptions}
                    value={row.operatorId}
                    onValueChange={(next) => updateServiceRow(idx, { operatorId: next })}
                  />

                  <Select
                    label="Loại dịch vụ"
                    size="sm"
                    options={serviceTypeOptions}
                    value={row.serviceType}
                    onValueChange={(next) =>
                      updateServiceRow(idx, {
                        serviceType: next as StationServiceType,
                        priceType:
                          next === StationServiceType.BATTERY_SWAP
                            ? ServicePriceType.PER_SWAP
                            : ServicePriceType.PER_KWH,
                      })
                    }
                  />

                  <Select
                    label="Trạng thái dịch vụ"
                    size="sm"
                    options={serviceStatusOptions}
                    value={row.status}
                    onValueChange={(next) =>
                      updateServiceRow(idx, { status: next as ServiceStatus })
                    }
                  />
                </div>

                {isSwap ? (
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                    <Input
                      label="Loại pin tương thích"
                      placeholder="VD: Selex BP-48V"
                      value={row.compatibleBatteryType}
                      onChange={(event) =>
                        updateServiceRow(idx, { compatibleBatteryType: event.target.value })
                      }
                      containerClassName="col-span-2 sm:col-span-1"
                    />
                    <Input
                      label="Tổng ngăn"
                      type="number"
                      min={0}
                      value={row.totalSlotCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { totalSlotCount: event.target.value })
                      }
                    />
                    <Input
                      label="Đang vận hành"
                      type="number"
                      min={0}
                      value={row.operationalSlotCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { operationalSlotCount: event.target.value })
                      }
                    />
                    <Input
                      label="Pin đầy sẵn"
                      type="number"
                      min={0}
                      value={row.readyBatteryCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { readyBatteryCount: event.target.value })
                      }
                    />
                  </div>
                ) : (
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                    <Select
                      label="Chuẩn đầu nối"
                      size="sm"
                      options={connectorOptions}
                      value={row.connectorTypeCode}
                      onValueChange={(next) => updateServiceRow(idx, { connectorTypeCode: next })}
                    />
                    <Select
                      label="Dòng điện"
                      size="sm"
                      options={currentTypeOptions}
                      value={row.currentType}
                      onValueChange={(next) =>
                        updateServiceRow(idx, { currentType: next as ChargingCurrentType })
                      }
                    />
                    <Input
                      label="Công suất (kW)"
                      type="number"
                      step="0.1"
                      min={0.1}
                      placeholder="60"
                      value={row.maxPowerKw}
                      onChange={(event) => updateServiceRow(idx, { maxPowerKw: event.target.value })}
                    />
                    <Input
                      label="Tổng cổng"
                      type="number"
                      min={0}
                      value={row.totalPortCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { totalPortCount: event.target.value })
                      }
                    />
                    <Input
                      label="Đang vận hành"
                      type="number"
                      min={0}
                      value={row.operationalPortCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { operationalPortCount: event.target.value })
                      }
                    />
                    <Input
                      label="Cổng trống"
                      type="number"
                      min={0}
                      value={row.availablePortCount}
                      onChange={(event) =>
                        updateServiceRow(idx, { availablePortCount: event.target.value })
                      }
                    />
                  </div>
                )}

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-1 border-t border-border/60">
                  <Select
                    label="Loại giá tham khảo"
                    size="sm"
                    options={priceTypeOptions}
                    value={row.priceType}
                    onValueChange={(next) =>
                      updateServiceRow(idx, { priceType: next as ServicePriceType })
                    }
                  />
                  <Input
                    label="Mức giá (VND)"
                    type="number"
                    min={0}
                    step={1}
                    placeholder="VD: 3858"
                    value={row.priceAmount}
                    onChange={(event) => updateServiceRow(idx, { priceAmount: event.target.value })}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {formError && (
        <div
          role="alert"
          className="rounded-xl border border-status-danger/25 bg-status-danger-bg px-3.5 py-2.5 text-xs font-medium text-status-danger"
        >
          {formError}
        </div>
      )}

      <div className="flex items-center justify-end gap-2 pt-2 border-t border-border">
        <Button type="button" variant="secondary" size="md" onClick={onClose}>
          Hủy
        </Button>
        <Button type="submit" size="md" isLoading={isSaving}>
          {initialDetail ? 'Lưu cập nhật trạm' : 'Tạo trạm sạc'}
        </Button>
      </div>
    </form>
  );
}

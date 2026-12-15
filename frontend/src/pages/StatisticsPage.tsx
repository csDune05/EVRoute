import {
  ArrowLeft,
  BarChart3,
  Building2,
  MapPin,
  Plug,
  RefreshCw,
  Zap,
} from 'lucide-react';
import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip as RechartsTooltip,
  XAxis,
  YAxis,
} from 'recharts';

import { useAuth } from '@/features/auth';
import { useOperators } from '@/features/stations';
import {
  prepareTopBuckets,
  StationDensityMap,
  StationStatisticDimension,
  useStationStatistics,
} from '@/features/statistics';
import type { StatisticsFilterParams } from '@/features/statistics';
import { PageHeader } from '@/shared/components/layout';
import { Button, Card, EmptyState, ErrorBanner, Select, Skeleton } from '@/shared/components/ui';
import { StationServiceType, StationStatus } from '@/shared/constants/evEnums';
import { SERVICE_TYPE_LABELS, STATION_STATUS_LABELS } from '@/shared/constants/labels';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { cn } from '@/shared/lib/cn';
import { formatDateTime } from '@/shared/lib/formatters';

const SERVICE_CHART_COLORS = ['#059669', '#0284c7', '#d97706', '#0d9488', '#64748b'] as const;
const BAR_PRIMARY_COLOR = '#059669';
const BAR_SECONDARY_COLOR = '#0284c7';
const BAR_ACCENT_COLOR = '#0d9488';

const NUMBER_FORMATTER = new Intl.NumberFormat('vi-VN');

export function StatisticsPage() {
  const navigate = useNavigate();
  const { isAdmin } = useAuth();

  const [selectedServiceTypes, setSelectedServiceTypes] = useState<StationServiceType[]>([]);
  const [selectedStatus, setSelectedStatus] = useState<string>('');
  const [selectedOperatorId, setSelectedOperatorId] = useState<string>('');

  const operatorsQuery = useOperators();

  const filters = useMemo<StatisticsFilterParams>(
    () => ({
      serviceTypes: selectedServiceTypes.length > 0 ? selectedServiceTypes : undefined,
      statuses: selectedStatus ? [selectedStatus as StationStatus] : undefined,
      operatorIds: selectedOperatorId ? [selectedOperatorId] : undefined,
    }),
    [selectedOperatorId, selectedServiceTypes, selectedStatus],
  );

  const byServiceQuery = useStationStatistics(StationStatisticDimension.SERVICE_TYPE, filters);
  const byAreaQuery = useStationStatistics(StationStatisticDimension.ADMINISTRATIVE_AREA, filters);
  const byOperatorQuery = useStationStatistics(StationStatisticDimension.OPERATOR, filters);
  const byConnectorQuery = useStationStatistics(StationStatisticDimension.CONNECTOR_TYPE, filters);

  const serviceBuckets = useMemo(
    () =>
      prepareTopBuckets(
        byServiceQuery.data?.buckets ?? [],
        StationStatisticDimension.SERVICE_TYPE,
        6,
      ),
    [byServiceQuery.data?.buckets],
  );

  const areaBuckets = useMemo(
    () =>
      prepareTopBuckets(
        byAreaQuery.data?.buckets ?? [],
        StationStatisticDimension.ADMINISTRATIVE_AREA,
        10,
      ),
    [byAreaQuery.data?.buckets],
  );

  const operatorBuckets = useMemo(
    () =>
      prepareTopBuckets(
        byOperatorQuery.data?.buckets ?? [],
        StationStatisticDimension.OPERATOR,
        8,
        true,
      ),
    [byOperatorQuery.data?.buckets],
  );

  const connectorBuckets = useMemo(
    () =>
      prepareTopBuckets(
        byConnectorQuery.data?.buckets ?? [],
        StationStatisticDimension.CONNECTOR_TYPE,
        8,
      ),
    [byConnectorQuery.data?.buckets],
  );

  const statusOptions = useMemo(
    () => [
      { value: '', label: 'Mọi trạng thái trạm' },
      { value: StationStatus.ACTIVE, label: STATION_STATUS_LABELS.ACTIVE },
      { value: StationStatus.MAINTENANCE, label: STATION_STATUS_LABELS.MAINTENANCE },
      {
        value: StationStatus.TEMPORARILY_CLOSED,
        label: STATION_STATUS_LABELS.TEMPORARILY_CLOSED,
      },
      { value: StationStatus.INACTIVE, label: STATION_STATUS_LABELS.INACTIVE },
    ],
    [],
  );

  const operatorOptions = useMemo(() => {
    const items = (operatorsQuery.data ?? []).map((op) => ({
      value: op.id,
      label: op.name,
    }));

    return [{ value: '', label: 'Tất cả nhà vận hành' }, ...items];
  }, [operatorsQuery.data]);

  const toggleServiceType = (serviceType: StationServiceType) => {
    setSelectedServiceTypes((prev) =>
      prev.includes(serviceType)
        ? prev.filter((item) => item !== serviceType)
        : [...prev, serviceType],
    );
  };

  const hasActiveFilter =
    selectedServiceTypes.length > 0 || Boolean(selectedStatus) || Boolean(selectedOperatorId);

  const handleResetFilters = () => {
    setSelectedServiceTypes([]);
    setSelectedStatus('');
    setSelectedOperatorId('');
  };

  const isAnyFetching =
    byServiceQuery.isFetching ||
    byAreaQuery.isFetching ||
    byOperatorQuery.isFetching ||
    byConnectorQuery.isFetching;

  const handleRefreshAll = () => {
    void Promise.all([
      byServiceQuery.refetch(),
      byAreaQuery.refetch(),
      byOperatorQuery.refetch(),
      byConnectorQuery.refetch(),
    ]);
  };

  const totalStations = byServiceQuery.data?.stationCount ?? null;
  const totalServices = byServiceQuery.data?.serviceCount ?? null;
  const operatorCount = byOperatorQuery.data?.buckets.filter((b) => b.stationCount > 0).length ?? null;
  const leadingArea = areaBuckets[0] ?? null;

  return (
    <div className="flex flex-col min-h-full">
      <PageHeader
        title="Thống kê hạ tầng sạc Hà Nội"
        subtitle="Số liệu tổng hợp trực tiếp theo loại dịch vụ, khu vực hành chính, nhà vận hành và mật độ bản đồ"
        actions={
          <div className="flex items-center gap-2">
            <Button
              variant="secondary"
              size="sm"
              isLoading={isAnyFetching}
              leftIcon={<RefreshCw className="h-3.5 w-3.5" />}
              onClick={handleRefreshAll}
            >
              Làm mới
            </Button>
            <Button
              variant="secondary"
              size="sm"
              leftIcon={<ArrowLeft className="h-3.5 w-3.5" />}
              onClick={() => navigate(isAdmin ? ROUTE_PATHS.ADMIN : ROUTE_PATHS.EXPLORE)}
            >
              {isAdmin ? 'Về trang quản trị' : 'Về bản đồ'}
            </Button>
          </div>
        }
      />

      <div className="mx-auto w-full max-w-6xl p-4 lg:p-6 space-y-5">
        {/* Thanh lọc dữ liệu thống kê */}
        <Card padding="sm" className="space-y-3">
          <div className="flex flex-wrap items-center gap-2">
            {(
              [
                StationServiceType.CAR_CHARGING,
                StationServiceType.MOTORBIKE_CHARGING,
                StationServiceType.BATTERY_SWAP,
              ] as const
            ).map((type) => {
              const active = selectedServiceTypes.includes(type);

              return (
                <button
                  key={type}
                  type="button"
                  onClick={() => toggleServiceType(type)}
                  className={cn(
                    'inline-flex h-8 items-center rounded-full border px-3 text-xs font-semibold transition-all whitespace-nowrap cursor-pointer',
                    active
                      ? 'border-brand bg-brand-soft text-brand'
                      : 'border-border bg-canvas text-ink-secondary hover:border-border-strong hover:text-ink-primary',
                  )}
                >
                  {SERVICE_TYPE_LABELS[type]}
                </button>
              );
            })}

            {hasActiveFilter && (
              <button
                type="button"
                onClick={handleResetFilters}
                className="text-xs font-semibold text-route hover:underline ml-auto cursor-pointer"
              >
                Xóa bộ lọc
              </button>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
            <Select
              ariaLabel="Lọc theo trạng thái trạm"
              size="sm"
              options={statusOptions}
              value={selectedStatus}
              onValueChange={setSelectedStatus}
            />

            <Select
              ariaLabel="Lọc theo nhà vận hành"
              size="sm"
              options={operatorOptions}
              value={selectedOperatorId}
              onValueChange={setSelectedOperatorId}
            />
          </div>
        </Card>

        {/* 4 thẻ KPI tổng hợp */}
        <div className="grid grid-cols-2 lg:grid-cols-4 gap-3">
          <Card padding="sm" className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <MapPin className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
              <span>Tổng số trạm</span>
            </p>
            {byServiceQuery.isLoading ? (
              <Skeleton className="h-7 w-20" />
            ) : (
              <p className="ev-metric text-ink-primary">
                {totalStations !== null ? NUMBER_FORMATTER.format(totalStations) : '—'}
              </p>
            )}
          </Card>

          <Card padding="sm" className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <Zap className="h-3.5 w-3.5 text-route" aria-hidden="true" />
              <span>Tổng dịch vụ sạc/đổi pin</span>
            </p>
            {byServiceQuery.isLoading ? (
              <Skeleton className="h-7 w-20" />
            ) : (
              <p className="ev-metric text-route">
                {totalServices !== null ? NUMBER_FORMATTER.format(totalServices) : '—'}
              </p>
            )}
          </Card>

          <Card padding="sm" className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <Building2 className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
              <span>Nhà vận hành có trạm</span>
            </p>
            {byOperatorQuery.isLoading ? (
              <Skeleton className="h-7 w-16" />
            ) : (
              <p className="ev-metric text-ink-primary">
                {operatorCount !== null ? NUMBER_FORMATTER.format(operatorCount) : '—'}
              </p>
            )}
          </Card>

          <Card padding="sm" className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <BarChart3 className="h-3.5 w-3.5 text-status-warn" aria-hidden="true" />
              <span>Khu vực dẫn đầu</span>
            </p>
            {byAreaQuery.isLoading ? (
              <Skeleton className="h-7 w-28" />
            ) : leadingArea ? (
              <div>
                <p className="ev-title-card truncate">{leadingArea.label}</p>
                <p className="ev-caption tabular-nums">
                  {NUMBER_FORMATTER.format(leadingArea.stationCount)} trạm
                </p>
              </div>
            ) : (
              <p className="ev-empty-value">Chưa có dữ liệu</p>
            )}
          </Card>
        </div>

        {/* Biểu đồ Recharts */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {/* 1. Phân bổ theo Loại dịch vụ */}
          <Card className="space-y-3">
            <div>
              <h2 className="ev-title-section">Phân bổ theo loại dịch vụ</h2>
              <p className="ev-caption mt-0.5">
                Tỷ trọng trạm hỗ trợ sạc ô tô, sạc xe máy và tủ đổi pin
              </p>
            </div>

            {byServiceQuery.isError ? (
              <ErrorBanner error={byServiceQuery.error} onRetry={() => void byServiceQuery.refetch()} />
            ) : byServiceQuery.isLoading ? (
              <Skeleton className="h-64 w-full rounded-xl" />
            ) : serviceBuckets.length === 0 ? (
              <EmptyState
                icon={<Zap className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
                title="Không có dữ liệu phù hợp bộ lọc"
                className="py-10"
              />
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 items-center">
                <div className="h-56 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={serviceBuckets}
                        dataKey="stationCount"
                        nameKey="label"
                        cx="50%"
                        cy="50%"
                        innerRadius={48}
                        outerRadius={82}
                        paddingAngle={3}
                      >
                        {serviceBuckets.map((entry, idx) => (
                          <Cell
                            key={entry.key}
                            fill={SERVICE_CHART_COLORS[idx % SERVICE_CHART_COLORS.length]}
                          />
                        ))}
                      </Pie>
                      <RechartsTooltip
                        formatter={(value) => [`${NUMBER_FORMATTER.format(Number(value))} trạm`, 'Số trạm']}
                      />
                    </PieChart>
                  </ResponsiveContainer>
                </div>

                <ul className="space-y-2">
                  {serviceBuckets.map((item, idx) => {
                    const share =
                      totalStations && totalStations > 0
                        ? Math.round((item.stationCount / totalStations) * 100)
                        : 0;

                    return (
                      <li
                        key={item.key}
                        className="flex items-center justify-between gap-2 rounded-xl border border-border bg-canvas px-3 py-2"
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <span
                            className="h-3 w-3 rounded-full shrink-0"
                            style={{
                              backgroundColor:
                                SERVICE_CHART_COLORS[idx % SERVICE_CHART_COLORS.length],
                            }}
                          />
                          <span className="ev-meta font-semibold text-ink-primary truncate">
                            {item.label}
                          </span>
                        </div>
                        <span className="ev-caption font-semibold text-ink-primary tabular-nums whitespace-nowrap">
                          {NUMBER_FORMATTER.format(item.stationCount)} ({share}%)
                        </span>
                      </li>
                    );
                  })}
                </ul>
              </div>
            )}
          </Card>

          {/* 2. Top 10 khu vực hành chính */}
          <Card className="space-y-3">
            <div>
              <h2 className="ev-title-section">Top khu vực hành chính</h2>
              <p className="ev-caption mt-0.5">
                10 quận/huyện/xã tập trung nhiều điểm sạc nhất tại Hà Nội
              </p>
            </div>

            {byAreaQuery.isError ? (
              <ErrorBanner error={byAreaQuery.error} onRetry={() => void byAreaQuery.refetch()} />
            ) : byAreaQuery.isLoading ? (
              <Skeleton className="h-64 w-full rounded-xl" />
            ) : areaBuckets.length === 0 ? (
              <EmptyState
                icon={<MapPin className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
                title="Không có dữ liệu theo khu vực"
                className="py-10"
              />
            ) : (
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={areaBuckets}
                    layout="vertical"
                    margin={{ top: 4, right: 16, left: 8, bottom: 4 }}
                  >
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" horizontal={false} />
                    <XAxis type="number" tick={{ fontSize: 11, fill: '#64748b' }} />
                    <YAxis
                      type="category"
                      dataKey="label"
                      width={118}
                      tick={{ fontSize: 11, fill: '#334155' }}
                    />
                    <RechartsTooltip
                      formatter={(value) => [`${NUMBER_FORMATTER.format(Number(value))} trạm`, 'Số trạm']}
                    />
                    <Bar
                      dataKey="stationCount"
                      fill={BAR_PRIMARY_COLOR}
                      radius={[0, 6, 6, 0]}
                      barSize={16}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>

          {/* 3. Phân bổ theo Nhà vận hành */}
          <Card className="space-y-3">
            <div>
              <h2 className="ev-title-section">Phân bổ theo nhà vận hành</h2>
              <p className="ev-caption mt-0.5">
                Số lượng trạm đang triển khai theo từng thương hiệu / đơn vị vận hành
              </p>
            </div>

            {byOperatorQuery.isError ? (
              <ErrorBanner
                error={byOperatorQuery.error}
                onRetry={() => void byOperatorQuery.refetch()}
              />
            ) : byOperatorQuery.isLoading ? (
              <Skeleton className="h-64 w-full rounded-xl" />
            ) : operatorBuckets.length === 0 ? (
              <EmptyState
                icon={<Building2 className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
                title="Không có dữ liệu nhà vận hành"
                className="py-10"
              />
            ) : (
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={operatorBuckets}
                    layout="vertical"
                    margin={{ top: 4, right: 16, left: 8, bottom: 4 }}
                  >
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" horizontal={false} />
                    <XAxis type="number" tick={{ fontSize: 11, fill: '#64748b' }} />
                    <YAxis
                      type="category"
                      dataKey="label"
                      width={118}
                      tick={{ fontSize: 11, fill: '#334155' }}
                    />
                    <RechartsTooltip
                      formatter={(value) => [`${NUMBER_FORMATTER.format(Number(value))} trạm`, 'Số trạm']}
                    />
                    <Bar
                      dataKey="stationCount"
                      fill={BAR_SECONDARY_COLOR}
                      radius={[0, 6, 6, 0]}
                      barSize={16}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>

          {/* 4. Phân bổ theo Chuẩn đầu nối */}
          <Card className="space-y-3">
            <div>
              <h2 className="ev-title-section">Phân bổ theo chuẩn đầu nối</h2>
              <p className="ev-caption mt-0.5">
                Thống kê các loại cổng sạc phổ biến (CCS2, Type 2, CHAdeMO, GB/T...)
              </p>
            </div>

            {byConnectorQuery.isError ? (
              <ErrorBanner
                error={byConnectorQuery.error}
                onRetry={() => void byConnectorQuery.refetch()}
              />
            ) : byConnectorQuery.isLoading ? (
              <Skeleton className="h-64 w-full rounded-xl" />
            ) : connectorBuckets.length === 0 ? (
              <EmptyState
                icon={<Plug className="h-5 w-5 text-ink-muted" aria-hidden="true" />}
                title="Không có dữ liệu chuẩn đầu nối"
                className="py-10"
              />
            ) : (
              <div className="h-64 w-full">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={connectorBuckets}
                    margin={{ top: 8, right: 12, left: 0, bottom: 16 }}
                  >
                    <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                    <XAxis
                      dataKey="label"
                      tick={{ fontSize: 11, fill: '#334155' }}
                      interval={0}
                      angle={-15}
                      textAnchor="end"
                    />
                    <YAxis tick={{ fontSize: 11, fill: '#64748b' }} />
                    <RechartsTooltip
                      formatter={(value) => [`${NUMBER_FORMATTER.format(Number(value))} trạm`, 'Số trạm']}
                    />
                    <Bar
                      dataKey="stationCount"
                      fill={BAR_ACCENT_COLOR}
                      radius={[6, 6, 0, 0]}
                      barSize={28}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            )}
          </Card>
        </div>

        {/* Bản đồ mật độ trạm sạc Hà Nội */}
        <StationDensityMap filters={filters} />

        {byServiceQuery.data?.generatedAt && (
          <p className="ev-caption text-right">
            Dữ liệu tổng hợp lúc {formatDateTime(byServiceQuery.data.generatedAt)}
          </p>
        )}
      </div>
    </div>
  );
}

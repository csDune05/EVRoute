import { useQuery } from '@tanstack/react-query';
import { ArrowRight, MapPin, RefreshCw, Server, Users, Zap } from 'lucide-react';
import { Link } from 'react-router-dom';

import { useAdminUsersList } from '@/features/admin';
import { StationStatisticDimension, useStationStatistics } from '@/features/statistics';
import { fetchSystemHealth } from '@/shared/api/healthApi';
import { Badge, Button, Card, Skeleton } from '@/shared/components/ui';
import { StationStatus } from '@/shared/constants/evEnums';
import { ROUTE_PATHS } from '@/shared/constants/routes';
import { useToast } from '@/shared/hooks/toastContext';
import { formatDateTime } from '@/shared/lib/formatters';

interface ServiceHealthRow {
  key: string;
  name: string;
  description: string;
  ok: boolean;
}

const NUMBER_FORMATTER = new Intl.NumberFormat('vi-VN');

export function AdminOverviewPage() {
  const { pushToast } = useToast();

  const healthQuery = useQuery({
    queryKey: ['admin', 'system', 'health'],
    queryFn: ({ signal }) => fetchSystemHealth(signal),
    staleTime: 30_000,
    refetchInterval: 60_000,
  });

  const allStationsStatsQuery = useStationStatistics(StationStatisticDimension.SERVICE_TYPE);
  const activeStationsStatsQuery = useStationStatistics(StationStatisticDimension.SERVICE_TYPE, {
    statuses: [StationStatus.ACTIVE],
  });
  const usersSummaryQuery = useAdminUsersList({ page: 1, size: 1 });

  const data = healthQuery.data;

  const rows: ServiceHealthRow[] = data
    ? [
        {
          key: 'gateway',
          name: 'API Gateway',
          description: 'Cổng định tuyến, CORS và xác thực JWT',
          ok: data.gatewayOk,
        },
        {
          key: 'charging',
          name: 'Dịch vụ Hạ tầng Trạm sạc',
          description: 'Dữ liệu trạm sạc, bộ lọc không gian PostGIS & Kafka Outbox',
          ok: data.chargingOk,
        },
        {
          key: 'routing',
          name: 'Dịch vụ Dẫn đường & Hành trình EV',
          description: 'Đồ thị đường bộ Hà Nội pgRouting & định tuyến theo pin',
          ok: data.routingOk,
        },
        {
          key: 'iam',
          name: 'Dịch vụ Tài khoản & Phân quyền (IAM)',
          description: 'Đăng nhập, làm mới phiên, hồ sơ người dùng và phân quyền',
          ok: data.iamOk,
        },
        {
          key: 'assistant',
          name: 'Trợ lý thông minh EVRoute AI',
          description: 'Hỏi đáp đa nhà cung cấp LLM, gọi công cụ thật & đồng bộ bản đồ',
          ok: data.assistantOk,
        },
      ]
    : [];

  const handleRefresh = async () => {
    const [healthResult] = await Promise.all([
      healthQuery.refetch(),
      allStationsStatsQuery.refetch(),
      activeStationsStatsQuery.refetch(),
      usersSummaryQuery.refetch(),
    ]);
    const snapshot = healthResult.data;
    const allOk = Boolean(
      snapshot?.gatewayOk &&
        snapshot?.chargingOk &&
        snapshot?.routingOk &&
        snapshot?.iamOk &&
        snapshot?.assistantOk,
    );

    pushToast({
      title: allOk ? 'Toàn bộ dịch vụ hoạt động ổn định' : 'Phát hiện dịch vụ chưa phản hồi',
      description: allOk
        ? 'Cả 5 dịch vụ hệ thống đều sẵn sàng tiếp nhận yêu cầu.'
        : 'Vui lòng kiểm tra các dịch vụ đang báo trạng thái gián đoạn bên dưới.',
      tone: allOk ? 'ok' : 'warn',
    });
  };

  return (
    <div className="mx-auto max-w-6xl space-y-5">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="ev-title-page">Tổng quan & Trạng thái hệ thống</h1>
          <p className="mt-1 ev-body">
            Theo dõi số liệu vận hành trực tiếp và kết nối các dịch vụ cốt lõi của EVRoute.
          </p>
        </div>

        <Button
          variant="secondary"
          size="sm"
          isLoading={healthQuery.isFetching}
          leftIcon={<RefreshCw className="h-4 w-4" />}
          onClick={() => void handleRefresh()}
        >
          Kiểm tra lại
        </Button>
      </div>

      {/* KPI tổng quan vận hành */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
        <Card padding="sm" className="flex items-start justify-between gap-3">
          <div className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <MapPin className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
              <span>Trạm sạc toàn hệ thống</span>
            </p>
            {allStationsStatsQuery.isLoading ? (
              <Skeleton className="h-7 w-20" />
            ) : (
              <p className="ev-metric text-ink-primary">
                {allStationsStatsQuery.data
                  ? NUMBER_FORMATTER.format(allStationsStatsQuery.data.stationCount)
                  : '—'}
              </p>
            )}
            <p className="ev-caption tabular-nums">
              Đang hoạt động:{' '}
              {activeStationsStatsQuery.data
                ? NUMBER_FORMATTER.format(activeStationsStatsQuery.data.stationCount)
                : '—'}
            </p>
          </div>
          <Link
            to={ROUTE_PATHS.ADMIN_STATIONS}
            className="inline-flex items-center gap-1 text-xs font-semibold text-brand hover:underline shrink-0"
          >
            <span>Quản lý</span>
            <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
          </Link>
        </Card>

        <Card padding="sm" className="flex items-start justify-between gap-3">
          <div className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <Zap className="h-3.5 w-3.5 text-route" aria-hidden="true" />
              <span>Tổng dịch vụ sạc / đổi pin</span>
            </p>
            {allStationsStatsQuery.isLoading ? (
              <Skeleton className="h-7 w-20" />
            ) : (
              <p className="ev-metric text-route">
                {allStationsStatsQuery.data
                  ? NUMBER_FORMATTER.format(allStationsStatsQuery.data.serviceCount)
                  : '—'}
              </p>
            )}
            <p className="ev-caption">Bao gồm sạc ô tô, xe máy và đổi pin</p>
          </div>
          <Link
            to={ROUTE_PATHS.STATISTICS}
            className="inline-flex items-center gap-1 text-xs font-semibold text-route hover:underline shrink-0"
          >
            <span>Biểu đồ</span>
            <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
          </Link>
        </Card>

        <Card padding="sm" className="flex items-start justify-between gap-3">
          <div className="space-y-1">
            <p className="ev-caption flex items-center gap-1.5">
              <Users className="h-3.5 w-3.5 text-brand" aria-hidden="true" />
              <span>Tài khoản thành viên</span>
            </p>
            {usersSummaryQuery.isLoading ? (
              <Skeleton className="h-7 w-16" />
            ) : (
              <p className="ev-metric text-ink-primary">
                {usersSummaryQuery.data
                  ? NUMBER_FORMATTER.format(usersSummaryQuery.data.page.totalElements)
                  : '—'}
              </p>
            )}
            <p className="ev-caption">Quản lý phân quyền & trạng thái khóa</p>
          </div>
          <Link
            to={ROUTE_PATHS.ADMIN_USERS}
            className="inline-flex items-center gap-1 text-xs font-semibold text-brand hover:underline shrink-0"
          >
            <span>Quản lý</span>
            <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
          </Link>
        </Card>
      </div>

      {/* Bảng kiểm tra kết nối 5 dịch vụ */}
      <Card className="space-y-4">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-soft text-brand">
              <Server className="h-5 w-5" aria-hidden="true" />
            </span>
            <div>
              <h2 className="ev-title-section">Trạng thái kết nối 5 dịch vụ</h2>
              <p className="ev-caption">Cập nhật lần cuối: {formatDateTime(data?.checkedAt)}</p>
            </div>
          </div>
        </div>

        {healthQuery.isLoading ? (
          <div className="space-y-2.5">
            <Skeleton className="h-14 w-full" />
            <Skeleton className="h-14 w-full" />
            <Skeleton className="h-14 w-full" />
            <Skeleton className="h-14 w-full" />
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {rows.map((row) => (
              <div
                key={row.key}
                className="flex items-start justify-between gap-3 rounded-xl border border-border bg-canvas px-4 py-3.5"
              >
                <div className="min-w-0">
                  <p className="ev-title-card">{row.name}</p>
                  <p className="mt-0.5 ev-caption leading-relaxed">{row.description}</p>
                </div>

                <Badge tone={row.ok ? 'ok' : 'danger'} size="sm" dot className="shrink-0">
                  {row.ok ? 'Hoạt động' : 'Không phản hồi'}
                </Badge>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}

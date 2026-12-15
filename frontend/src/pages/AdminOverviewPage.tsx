import { useQuery } from '@tanstack/react-query';
import { RefreshCw, Server } from 'lucide-react';

import { fetchSystemHealth } from '@/shared/api/healthApi';
import { Badge, Button, Card, Skeleton } from '@/shared/components/ui';
import { useToast } from '@/shared/hooks/toastContext';
import { formatDateTime } from '@/shared/lib/formatters';

interface ServiceHealthRow {
  key: string;
  name: string;
  description: string;
  ok: boolean;
}

export function AdminOverviewPage() {
  const { pushToast } = useToast();

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['admin', 'system', 'health'],
    queryFn: ({ signal }) => fetchSystemHealth(signal),
    staleTime: 30_000,
    refetchInterval: 60_000,
  });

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
      ]
    : [];

  const handleRefresh = async () => {
    const result = await refetch();
    const snapshot = result.data;
    const allOk = Boolean(
      snapshot?.gatewayOk && snapshot?.chargingOk && snapshot?.routingOk && snapshot?.iamOk,
    );

    pushToast({
      title: allOk ? 'Toàn bộ dịch vụ hoạt động ổn định' : 'Phát hiện dịch vụ chưa phản hồi',
      description: allOk
        ? 'Cả 4 dịch vụ hệ thống đều sẵn sàng tiếp nhận yêu cầu.'
        : 'Vui lòng kiểm tra các dịch vụ đang báo trạng thái gián đoạn bên dưới.',
      tone: allOk ? 'ok' : 'warn',
    });
  };

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-ink-primary">
            Tổng quan & Trạng thái hệ thống
          </h1>
          <p className="mt-1 text-sm text-ink-secondary">
            Theo dõi kết nối trực tiếp các dịch vụ cốt lõi của nền tảng EVRoute.
          </p>
        </div>

        <Button
          variant="secondary"
          size="sm"
          isLoading={isFetching}
          leftIcon={<RefreshCw className="h-4 w-4" />}
          onClick={() => void handleRefresh()}
        >
          Kiểm tra lại
        </Button>
      </div>

      <Card className="space-y-4">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-soft text-brand">
              <Server className="h-5 w-5" aria-hidden="true" />
            </span>
            <div>
              <h2 className="text-base font-semibold text-ink-primary">
                Trạng thái kết nối 4 dịch vụ
              </h2>
              <p className="text-xs text-ink-muted">
                Cập nhật lần cuối: {formatDateTime(data?.checkedAt)}
              </p>
            </div>
          </div>
        </div>

        {isLoading ? (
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
                  <p className="text-sm font-semibold text-ink-primary">{row.name}</p>
                  <p className="mt-0.5 text-xs text-ink-secondary leading-relaxed">
                    {row.description}
                  </p>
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

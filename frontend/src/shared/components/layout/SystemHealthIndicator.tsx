import { useQuery } from '@tanstack/react-query';
import { RefreshCw } from 'lucide-react';

import { fetchSystemHealth } from '@/shared/api/healthApi';
import { Badge } from '@/shared/components/ui/Badge';
import type { BadgeTone } from '@/shared/components/ui/Badge';
import { cn } from '@/shared/lib/cn';

export interface SystemHealthIndicatorProps {
  compact?: boolean;
  className?: string;
}

export function SystemHealthIndicator({ compact = false, className }: SystemHealthIndicatorProps) {
  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['system', 'health'],
    queryFn: ({ signal }) => fetchSystemHealth(signal),
    refetchInterval: 60_000,
    staleTime: 30_000,
  });

  const allOk = Boolean(
    data?.gatewayOk &&
      data?.chargingOk &&
      data?.routingOk &&
      data?.iamOk &&
      data?.assistantOk,
  );
  const partialOk = Boolean(
    data?.gatewayOk &&
      (!data?.chargingOk || !data?.routingOk || !data?.iamOk || !data?.assistantOk),
  );

  let tone: BadgeTone = 'unknown';
  let label = 'Đang kiểm tra';

  if (!isLoading && data) {
    if (allOk) {
      tone = 'ok';
      label = compact ? 'Trực tuyến' : 'Gateway & Dịch vụ sẵn sàng';
    } else if (partialOk) {
      tone = 'warn';
      label = compact ? 'Gián đoạn nhẹ' : 'Một số dịch vụ gián đoạn';
    } else {
      tone = 'danger';
      label = compact ? 'Ngoại tuyến' : 'Mất kết nối Gateway';
    }
  }

  return (
    <button
      type="button"
      onClick={() => {
        void refetch();
      }}
      title="Nhấn để kiểm tra lại trạng thái Gateway, Charging, Routing, IAM và EVRoute AI"
      className={cn(
        'inline-flex items-center gap-1.5 rounded-full cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brand/30',
        className,
      )}
    >
      <Badge tone={tone} size="sm" dot>
        {label}
      </Badge>
      <RefreshCw
        className={cn('h-3.5 w-3.5 text-ink-muted', isFetching && 'animate-spin')}
        aria-hidden="true"
      />
    </button>
  );
}

import { ArrowLeft, BatteryCharging, Navigation, Sliders } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

import { PageHeader } from '@/shared/components/layout';
import { Button, Card } from '@/shared/components/ui';
import { ROUTE_PATHS } from '@/shared/constants/routes';

export function RoutingPage() {
  const navigate = useNavigate();

  return (
    <div className="flex flex-col min-h-full">
      <PageHeader
        title="Dẫn đường & Tối ưu trạm EV"
        subtitle="Tìm tuyến đường thực tế, chọn trạm sạc tối ưu đa tiêu chí và lập kế hoạch theo pin"
        actions={
          <Button
            variant="secondary"
            size="sm"
            leftIcon={<ArrowLeft className="h-4 w-4" />}
            onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
          >
            Về bản đồ
          </Button>
        }
      />

      <div className="p-4 lg:p-6 max-w-5xl w-full mx-auto grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card className="space-y-2.5">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-route-soft text-route">
            <Navigation className="h-5 w-5" aria-hidden="true" />
          </span>
          <h2 className="text-sm font-semibold text-ink-primary">Điểm → Điểm</h2>
          <p className="text-xs text-ink-secondary leading-relaxed">
            Tính tuyến thực tế trên mạng đường Hà Nội cho Ô tô điện hoặc Xe máy điện theo lộ trình
            nhanh nhất hoặc ngắn nhất.
          </p>
        </Card>

        <Card className="space-y-2.5">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-soft text-brand">
            <Sliders className="h-5 w-5" aria-hidden="true" />
          </span>
          <h2 className="text-sm font-semibold text-ink-primary">Tìm trạm tối ưu</h2>
          <p className="text-xs text-ink-secondary leading-relaxed">
            Xếp hạng trạm sạc theo 5 tiêu chí: khoảng cách, thời gian đến, mức giá, công suất sạc và
            số chỗ trống trực tiếp.
          </p>
        </Card>

        <Card className="space-y-2.5">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-status-ok-bg text-status-ok">
            <BatteryCharging className="h-5 w-5" aria-hidden="true" />
          </span>
          <h2 className="text-sm font-semibold text-ink-primary">Hành trình theo pin</h2>
          <p className="text-xs text-ink-secondary leading-relaxed">
            Tự động đề xuất điểm dừng sạc hợp lý dọc tuyến khi mức pin hiện tại chưa đủ hoàn thành
            chuyến đi an toàn.
          </p>
        </Card>
      </div>
    </div>
  );
}

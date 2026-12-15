import { ArrowLeft, BarChart3 } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

import { PageHeader } from '@/shared/components/layout';
import { Button, EmptyState } from '@/shared/components/ui';
import { ROUTE_PATHS } from '@/shared/constants/routes';

export function StatisticsPage() {
  const navigate = useNavigate();

  return (
    <div className="flex flex-col min-h-full">
      <PageHeader
        title="Thống kê hạ tầng sạc Hà Nội"
        subtitle="Tổng quan số lượng trạm sạc, phân bổ theo nhà vận hành, loại dịch vụ và mật độ khu vực"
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

      <div className="p-4 lg:p-6 max-w-5xl w-full mx-auto">
        <EmptyState
          icon={<BarChart3 className="h-6 w-6 text-brand" aria-hidden="true" />}
          title="Biểu đồ thống kê hạ tầng sạc đang được cập nhật"
          description="Bạn có thể khám phá trực tiếp toàn bộ mạng lưới trạm sạc Hà Nội ngay trên bản đồ chính."
          action={
            <Button size="sm" onClick={() => navigate(ROUTE_PATHS.EXPLORE)}>
              Mở bản đồ trạm sạc
            </Button>
          }
        />
      </div>
    </div>
  );
}

import { ArrowLeft, MapPin } from 'lucide-react';
import { useNavigate, useParams } from 'react-router-dom';

import { PageHeader } from '@/shared/components/layout';
import { Button, EmptyState } from '@/shared/components/ui';
import { ROUTE_PATHS } from '@/shared/constants/routes';

export function StationDetailPage() {
  const { stationId } = useParams<{ stationId: string }>();
  const navigate = useNavigate();

  return (
    <div className="flex flex-col min-h-full">
      <PageHeader
        title="Thông tin chi tiết trạm sạc"
        subtitle={stationId ? `Mã trạm: ${stationId}` : undefined}
        actions={
          <Button
            variant="secondary"
            size="sm"
            onClick={() => navigate(ROUTE_PATHS.EXPLORE)}
            leftIcon={<ArrowLeft className="h-4 w-4" />}
          >
            Quay lại bản đồ
          </Button>
        }
      />

      <div className="p-4 lg:p-6 max-w-4xl w-full mx-auto">
        <EmptyState
          icon={<MapPin className="h-6 w-6 text-brand" aria-hidden="true" />}
          title="Đang hoàn thiện trang chi tiết đầy đủ cho trạm sạc"
          description="Trang này sẽ hiển thị danh sách từng cổng sạc, bảng giá theo khung giờ, lịch mở cửa 7 ngày và trạng thái khả dụng trực tiếp."
          action={
            <Button size="sm" onClick={() => navigate(ROUTE_PATHS.EXPLORE)}>
              Quay lại bản đồ
            </Button>
          }
        />
      </div>
    </div>
  );
}

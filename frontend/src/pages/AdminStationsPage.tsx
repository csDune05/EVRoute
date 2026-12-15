import { MapPin } from 'lucide-react';

import { EmptyState } from '@/shared/components/ui';

export function AdminStationsPage() {
  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-ink-primary">Quản lý trạm sạc</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Thêm mới, chỉnh sửa hồ sơ trạm sạc và cập nhật nhanh trạng thái chỗ trống trực tiếp.
        </p>
      </div>

      <EmptyState
        icon={<MapPin className="h-6 w-6 text-brand" aria-hidden="true" />}
        title="Bảng điều khiển quản lý trạm sạc đang được hoàn thiện"
        description="Các thao tác tạo mới, chỉnh sửa và cập nhật chỗ trống trực tiếp sẽ sớm sẵn sàng tại đây."
      />
    </div>
  );
}

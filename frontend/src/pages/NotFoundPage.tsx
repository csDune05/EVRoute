import { Compass } from 'lucide-react';
import { useNavigate } from 'react-router-dom';

import { ROUTE_PATHS } from '@/shared/constants/routes';
import { Button, EmptyState } from '@/shared/components/ui';

export function NotFoundPage() {
  const navigate = useNavigate();

  return (
    <div className="flex min-h-full items-center justify-center p-4">
      <EmptyState
        className="max-w-md w-full"
        icon={<Compass className="h-6 w-6 text-ink-muted" aria-hidden="true" />}
        title="Không tìm thấy trang yêu cầu (404)"
        description="Đường dẫn bạn truy cập không tồn tại hoặc đã thay đổi. Hãy quay về bản đồ khám phá trạm EVRoute."
        action={
          <Button onClick={() => navigate(ROUTE_PATHS.EXPLORE)}>Về bản đồ khám phá</Button>
        }
      />
    </div>
  );
}

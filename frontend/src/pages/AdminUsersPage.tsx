import { Users } from 'lucide-react';

import { EmptyState } from '@/shared/components/ui';

export function AdminUsersPage() {
  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-ink-primary">Quản lý tài khoản</h1>
        <p className="mt-1 text-sm text-ink-secondary">
          Tra cứu tài khoản thành viên, cập nhật trạng thái hoạt động và phân quyền quản trị.
        </p>
      </div>

      <EmptyState
        icon={<Users className="h-6 w-6 text-brand" aria-hidden="true" />}
        title="Danh sách quản lý tài khoản đang được hoàn thiện"
        description="Tính năng tra cứu, khóa/mở khóa và phân quyền tài khoản sẽ sớm sẵn sàng tại đây."
      />
    </div>
  );
}

import { Outlet } from 'react-router-dom';

import { BottomTabBar } from '@/app/layouts/BottomTabBar';
import { DesktopNavBar } from '@/app/layouts/DesktopNavBar';

export function MapLayout() {
  return (
    <div className="relative h-dvh w-full overflow-hidden bg-surface-subtle text-ink-primary">
      <DesktopNavBar variant="floating" />

      <main className="h-full w-full">
        <Outlet />
      </main>

      <BottomTabBar />
    </div>
  );
}

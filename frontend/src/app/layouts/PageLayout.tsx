import { Outlet } from 'react-router-dom';

import { BottomTabBar } from '@/app/layouts/BottomTabBar';
import { DesktopNavBar } from '@/app/layouts/DesktopNavBar';

export function PageLayout() {
  return (
    <div className="flex min-h-dvh w-full flex-col bg-canvas text-ink-primary">
      <DesktopNavBar variant="header" />

      <main className="flex-1 pb-20 lg:pb-8">
        <Outlet />
      </main>

      <BottomTabBar />
    </div>
  );
}

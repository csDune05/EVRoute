import { BrowserRouter, Route, Routes } from 'react-router-dom';

import { AdminLayout } from '@/app/layouts/AdminLayout';
import { MapLayout } from '@/app/layouts/MapLayout';
import { PageLayout } from '@/app/layouts/PageLayout';
import { AdminGuard, AuthModal, ProfileModal } from '@/features/auth';
import { AdminOverviewPage } from '@/pages/AdminOverviewPage';
import { AdminStationsPage } from '@/pages/AdminStationsPage';
import { AdminUsersPage } from '@/pages/AdminUsersPage';
import { ExploreMapPage } from '@/pages/ExploreMapPage';
import { NotFoundPage } from '@/pages/NotFoundPage';
import { RoutingPage } from '@/pages/RoutingPage';
import { StationDetailPage } from '@/pages/StationDetailPage';
import { StatisticsPage } from '@/pages/StatisticsPage';
import { ROUTE_PATHS } from '@/shared/constants/routes';

export function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<MapLayout />}>
          <Route path={ROUTE_PATHS.EXPLORE} element={<ExploreMapPage />} />
        </Route>

        <Route element={<PageLayout />}>
          <Route path={ROUTE_PATHS.ROUTING} element={<RoutingPage />} />
          <Route path={ROUTE_PATHS.STATISTICS} element={<StatisticsPage />} />
          <Route path={ROUTE_PATHS.STATION_DETAIL} element={<StationDetailPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>

        <Route element={<AdminGuard />}>
          <Route element={<AdminLayout />}>
            <Route path={ROUTE_PATHS.ADMIN} element={<AdminOverviewPage />} />
            <Route path={ROUTE_PATHS.ADMIN_STATIONS} element={<AdminStationsPage />} />
            <Route path={ROUTE_PATHS.ADMIN_USERS} element={<AdminUsersPage />} />
          </Route>
        </Route>
      </Routes>

      <AuthModal />
      <ProfileModal />
    </BrowserRouter>
  );
}

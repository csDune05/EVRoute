import { AuthProvider } from '@/features/auth';
import { RoutingSessionProvider } from '@/features/routing';
import { StationFilterProvider } from '@/features/stations';
import { QueryProvider } from '@/app/providers/QueryProvider';
import { ToastProvider } from '@/app/providers/ToastProvider';
import { AppRouter } from '@/app/router/AppRouter';
import { MapProvider } from '@/shared/map';

export function App() {
  return (
    <QueryProvider>
      <ToastProvider>
        <AuthProvider>
          <MapProvider>
            <StationFilterProvider>
              <RoutingSessionProvider>
                <AppRouter />
              </RoutingSessionProvider>
            </StationFilterProvider>
          </MapProvider>
        </AuthProvider>
      </ToastProvider>
    </QueryProvider>
  );
}

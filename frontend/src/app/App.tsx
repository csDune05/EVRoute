import { AuthProvider } from '@/features/auth';
import { RoutingSessionProvider } from '@/features/routing';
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
            <RoutingSessionProvider>
              <AppRouter />
            </RoutingSessionProvider>
          </MapProvider>
        </AuthProvider>
      </ToastProvider>
    </QueryProvider>
  );
}

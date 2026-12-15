import { AuthModal, AuthProvider, ProfileModal } from '@/features/auth';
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
            <AppRouter />
            <AuthModal />
            <ProfileModal />
          </MapProvider>
        </AuthProvider>
      </ToastProvider>
    </QueryProvider>
  );
}

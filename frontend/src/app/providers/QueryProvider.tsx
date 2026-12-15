import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState } from 'react';
import type { ReactNode } from 'react';

import { isApiProblemError } from '@/shared/api/problemDetails';

export interface QueryProviderProps {
  children: ReactNode;
}

function shouldRetryRequest(failureCount: number, error: unknown): boolean {
  if (failureCount >= 2) {
    return false;
  }

  if (isApiProblemError(error) && error.status >= 400 && error.status < 500) {
    return false;
  }

  return true;
}

export function QueryProvider({ children }: QueryProviderProps) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 60_000,
            gcTime: 5 * 60_000,
            refetchOnWindowFocus: false,
            retry: shouldRetryRequest,
          },
          mutations: {
            retry: false,
          },
        },
      }),
  );

  return <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>;
}

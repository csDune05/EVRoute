import { useCallback, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { AlertTriangle, CheckCircle2, Info, X, XCircle } from 'lucide-react';

import { ToastContext } from '@/shared/hooks/toastContext';
import type { ToastInput, ToastTone } from '@/shared/hooks/toastContext';
import { cn } from '@/shared/lib/cn';

interface ToastRecord extends ToastInput {
  id: string;
  tone: ToastTone;
}

export interface ToastProviderProps {
  children: ReactNode;
}

const MAX_TOASTS = 3;
const DEFAULT_DURATION_MS = 4000;

const TONE_BORDER_CLASSES: Record<ToastTone, string> = {
  ok: 'border-status-ok/30 bg-surface',
  warn: 'border-status-warn/30 bg-surface',
  danger: 'border-status-danger/30 bg-surface',
  info: 'border-route/30 bg-surface',
};

function renderToastIcon(tone: ToastTone) {
  switch (tone) {
    case 'ok':
      return <CheckCircle2 className="h-4 w-4 text-status-ok shrink-0 mt-0.5" aria-hidden="true" />;
    case 'warn':
      return (
        <AlertTriangle className="h-4 w-4 text-status-warn shrink-0 mt-0.5" aria-hidden="true" />
      );
    case 'danger':
      return <XCircle className="h-4 w-4 text-status-danger shrink-0 mt-0.5" aria-hidden="true" />;
    case 'info':
      return <Info className="h-4 w-4 text-route shrink-0 mt-0.5" aria-hidden="true" />;
  }
}

export function ToastProvider({ children }: ToastProviderProps) {
  const [toasts, setToasts] = useState<ToastRecord[]>([]);
  const counterRef = useRef(0);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((item) => item.id !== id));
  }, []);

  const pushToast = useCallback(
    (input: ToastInput) => {
      counterRef.current += 1;
      const id = `toast-${Date.now()}-${counterRef.current}`;
      const record: ToastRecord = {
        ...input,
        id,
        tone: input.tone ?? 'info',
      };

      setToasts((prev) => [...prev.slice(-(MAX_TOASTS - 1)), record]);

      const duration = input.durationMs ?? DEFAULT_DURATION_MS;
      if (duration > 0) {
        window.setTimeout(() => {
          dismissToast(id);
        }, duration);
      }
    },
    [dismissToast],
  );

  const value = useMemo(
    () => ({
      pushToast,
      dismissToast,
    }),
    [pushToast, dismissToast],
  );

  return (
    <ToastContext.Provider value={value}>
      {children}

      <div
        aria-live="polite"
        aria-label="Thông báo hệ thống"
        className="pointer-events-none fixed inset-x-3 bottom-20 z-50 flex flex-col gap-2 lg:inset-x-auto lg:top-16 lg:right-4 lg:bottom-auto lg:w-96"
      >
        {toasts.map((toast) => (
          <div
            key={toast.id}
            role="status"
            className={cn(
              'pointer-events-auto flex items-start gap-2.5 rounded-xl border p-3.5 shadow-lg',
              TONE_BORDER_CLASSES[toast.tone],
            )}
          >
            {renderToastIcon(toast.tone)}

            <div className="min-w-0 flex-1">
              <p className="text-sm font-semibold text-ink-primary">{toast.title}</p>
              {toast.description && (
                <p className="text-xs text-ink-secondary mt-0.5 leading-relaxed">
                  {toast.description}
                </p>
              )}
            </div>

            <button
              type="button"
              onClick={() => dismissToast(toast.id)}
              aria-label="Đóng thông báo"
              className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-ink-muted hover:bg-surface-subtle hover:text-ink-primary cursor-pointer shrink-0"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}
